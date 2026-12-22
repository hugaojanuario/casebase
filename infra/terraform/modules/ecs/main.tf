locals {
  domain  = "${var.name}.local"
  datadog = var.datadog_api_key_secret_arn != ""

  database_env = {
    DB_HOST       = var.database.host
    KAFKA_SERVERS = "broker.${local.domain}:19092"
    REDIS_HOST    = "broker.${local.domain}"
    AWS_REGION    = var.region
  }
  knowledge_env = merge(local.database_env, {
    SPRING_PROFILES_ACTIVE  = "bedrock"
    EMBEDDING_MODEL         = var.embedding_model
    CASEBASE_STORAGE_TYPE   = "s3"
    CASEBASE_STORAGE_BUCKET = var.bucket
  })
  api_key = { CASEBASE_API_KEY = var.api_key_secret_arn }

  services = {
    knowledge-api = {
      port    = 8080
      env     = local.knowledge_env
      secrets = merge(local.api_key, { DB_PASSWORD = "${var.database.secret_arn}:password::" })
    }
    knowledge-worker = {
      port    = 8081
      env     = local.knowledge_env
      secrets = merge(local.api_key, { DB_PASSWORD = "${var.database.secret_arn}:password::" })
    }
    triage-service = {
      port = 8082
      env = merge(local.database_env, {
        SPRING_PROFILES_ACTIVE = "bedrock"
        BEDROCK_CHAT_MODEL     = var.chat_model
        BEDROCK_INPUT_PRICE    = tostring(var.chat_model_prices.input)
        BEDROCK_OUTPUT_PRICE   = tostring(var.chat_model_prices.output)
        KNOWLEDGE_URL          = "http://knowledge-api.${local.domain}:8080"
      })
      secrets = merge(local.api_key, { TRIAGE_DB_PASSWORD = var.triage_password_secret_arn })
    }
  }

  datadog_env = local.datadog ? {
    DD_AGENT_HOST                     = "localhost"
    DD_ENV                            = var.env
    DD_VERSION                        = var.image_tag
    DD_LOGS_INJECTION                 = "true"
    DD_DATA_STREAMS_ENABLED           = "true"
    STATSD_ENABLED                    = "true"
    LOGGING_STRUCTURED_FORMAT_CONSOLE = "logstash"
    JAVA_TOOL_OPTIONS                 = "-javaagent:/opt/dd-java-agent.jar -XX:MaxRAMPercentage=75"
  } : {}

  datadog_agent = {
    name      = "datadog-agent"
    image     = "public.ecr.aws/datadog/agent:7"
    essential = false
    environment = [
      { name = "ECS_FARGATE", value = "true" },
      { name = "DD_SITE", value = var.datadog_site },
      { name = "DD_ENV", value = var.env },
      { name = "DD_APM_ENABLED", value = "true" },
    ]
    secrets          = [{ name = "DD_API_KEY", valueFrom = var.datadog_api_key_secret_arn }]
    logConfiguration = local.logs["datadog"]
  }

  # Creates the database user of the triage before the service starts, with the same script of the compose.
  database_roles = {
    name       = "database-roles"
    image      = "public.ecr.aws/docker/library/postgres:17-alpine"
    essential  = false
    entryPoint = ["bash", "-c", file("${path.module}/../../../docker/roles.sh")]
    environment = [
      { name = "PGHOST", value = var.database.host },
      { name = "PGUSER", value = "casebase" },
      { name = "PGDATABASE", value = "casebase" },
      { name = "PGSSLMODE", value = "require" },
    ]
    secrets = [
      { name = "PGPASSWORD", valueFrom = "${var.database.secret_arn}:password::" },
      { name = "TRIAGE_DB_PASSWORD", valueFrom = var.triage_password_secret_arn },
    ]
    logConfiguration = local.logs["database-roles"]
  }

  logs = { for prefix in concat(keys(local.services), ["datadog", "database-roles", "kafka", "redis"]) : prefix => {
    logDriver = "awslogs"
    options = {
      awslogs-group         = aws_cloudwatch_log_group.this.name
      awslogs-region        = var.region
      awslogs-stream-prefix = prefix
    }
  } }
}

resource "aws_cloudwatch_log_group" "this" {
  name              = "/ecs/${var.name}"
  retention_in_days = 3
}

resource "aws_ecs_cluster" "this" {
  name = var.name
}

resource "aws_ecs_cluster_capacity_providers" "this" {
  cluster_name       = aws_ecs_cluster.this.name
  capacity_providers = ["FARGATE", "FARGATE_SPOT"]
}

resource "aws_service_discovery_private_dns_namespace" "this" {
  name = local.domain
  vpc  = var.vpc_id
}

resource "aws_service_discovery_service" "this" {
  for_each = toset(["broker", "knowledge-api"])
  name     = each.key

  dns_config {
    namespace_id   = aws_service_discovery_private_dns_namespace.this.id
    routing_policy = "MULTIVALUE"

    dns_records {
      ttl  = 10
      type = "A"
    }
  }
}

# Kafka with one node and Redis in the same task (ADR 0010). Data is lost when the task stops: the outbox and
# POST /admin/reindex rebuild what matters.
resource "aws_ecs_task_definition" "broker" {
  family                   = "${var.name}-broker"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 512
  memory                   = 1024
  execution_role_arn       = aws_iam_role.execution.arn

  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }

  container_definitions = jsonencode([
    {
      name  = "kafka"
      image = "apache/kafka:4.2.0"
      environment = [for k, v in {
        KAFKA_NODE_ID                                  = "1"
        KAFKA_PROCESS_ROLES                            = "broker,controller"
        KAFKA_LISTENERS                                = "INTERNAL://:19092,CONTROLLER://:9093"
        KAFKA_ADVERTISED_LISTENERS                     = "INTERNAL://broker.${local.domain}:19092"
        KAFKA_LISTENER_SECURITY_PROTOCOL_MAP           = "INTERNAL:PLAINTEXT,CONTROLLER:PLAINTEXT"
        KAFKA_INTER_BROKER_LISTENER_NAME               = "INTERNAL"
        KAFKA_CONTROLLER_LISTENER_NAMES                = "CONTROLLER"
        KAFKA_CONTROLLER_QUORUM_VOTERS                 = "1@localhost:9093"
        KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR         = "1"
        KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR = "1"
        KAFKA_TRANSACTION_STATE_LOG_MIN_ISR            = "1"
        KAFKA_AUTO_CREATE_TOPICS_ENABLE                = "false"
        KAFKA_HEAP_OPTS                                = "-Xmx512m -Xms256m"
      } : { name = k, value = v }]
      logConfiguration = local.logs["kafka"]
    },
    {
      name             = "redis"
      image            = "public.ecr.aws/docker/library/redis:8.4-alpine"
      command          = ["redis-server", "--save", "", "--maxmemory", "64mb", "--maxmemory-policy", "allkeys-lru"]
      logConfiguration = local.logs["redis"]
    },
  ])
}

resource "aws_ecs_service" "broker" {
  name            = "broker"
  cluster         = aws_ecs_cluster.this.id
  task_definition = aws_ecs_task_definition.broker.arn
  desired_count   = 1
  launch_type     = "FARGATE"

  # Two brokers with the same id must never run together.
  deployment_minimum_healthy_percent = 0
  deployment_maximum_percent         = 100

  network_configuration {
    subnets          = var.subnet_ids
    security_groups  = [var.security_group_id]
    assign_public_ip = true
  }

  service_registries {
    registry_arn = aws_service_discovery_service.this["broker"].arn
  }
}

resource "aws_ecs_task_definition" "service" {
  for_each                 = local.services
  family                   = "${var.name}-${each.key}"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 512
  memory                   = local.datadog ? 2048 : 1024
  execution_role_arn       = aws_iam_role.execution.arn
  task_role_arn            = aws_iam_role.service[each.key].arn

  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }

  container_definitions = jsonencode(concat(
    [merge({
      name         = each.key
      image        = "${var.repository_urls[each.key]}:${var.image_tag}"
      essential    = true
      portMappings = [{ containerPort = each.value.port }]
      environment = [for k, v in merge(each.value.env, local.datadog_env, local.datadog ? { DD_SERVICE = each.key } : {}) :
      { name = k, value = v }]
      secrets          = [for k, v in each.value.secrets : { name = k, valueFrom = v }]
      logConfiguration = local.logs[each.key]
      }, each.key == "triage-service" ? {
      dependsOn = [{ containerName = "database-roles", condition = "SUCCESS" }]
    } : {})],
    each.key == "triage-service" ? [local.database_roles] : [],
    local.datadog ? [local.datadog_agent] : [],
  ))
}

resource "aws_ecs_service" "service" {
  for_each        = local.services
  name            = each.key
  cluster         = aws_ecs_cluster.this.id
  task_definition = aws_ecs_task_definition.service[each.key].arn
  desired_count   = 1

  # The way in: port forwarding through SSM, see the Makefile.
  enable_execute_command = true

  capacity_provider_strategy {
    capacity_provider = "FARGATE_SPOT"
    weight            = 1
  }

  network_configuration {
    subnets          = var.subnet_ids
    security_groups  = [var.security_group_id]
    assign_public_ip = true
  }

  dynamic "service_registries" {
    for_each = each.key == "knowledge-api" ? [1] : []
    content {
      registry_arn = aws_service_discovery_service.this["knowledge-api"].arn
    }
  }

  depends_on = [aws_ecs_cluster_capacity_providers.this, aws_ecs_service.broker]
}

output "cluster" {
  value = aws_ecs_cluster.this.name
}
