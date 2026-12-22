data "aws_iam_policy_document" "assume" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

# Used by ECS itself, to pull images, write logs and read secrets.
resource "aws_iam_role" "execution" {
  name               = "${var.name}-execution"
  assume_role_policy = data.aws_iam_policy_document.assume.json
}

resource "aws_iam_role_policy_attachment" "execution" {
  role       = aws_iam_role.execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_iam_role_policy" "secrets" {
  name = "read-secrets"
  role = aws_iam_role.execution.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = "secretsmanager:GetSecretValue"
      Resource = compact([var.database.secret_arn, var.api_key_secret_arn, var.triage_password_secret_arn,
      var.datadog_api_key_secret_arn])
    }]
  })
}

# Used by the code of each service, with only what it needs.
locals {
  tunnel = {
    Effect = "Allow"
    Action = ["ssmmessages:CreateControlChannel", "ssmmessages:CreateDataChannel", "ssmmessages:OpenControlChannel",
    "ssmmessages:OpenDataChannel"]
    Resource = "*"
  }
  embeddings = {
    Effect   = "Allow"
    Action   = "bedrock:InvokeModel"
    Resource = "arn:aws:bedrock:${var.region}::foundation-model/${var.embedding_model}"
  }
  # An inference profile (us.*, global.*) also needs access to the model it points to, in other regions.
  chat_model_name = replace(var.chat_model, "/^(us|eu|apac|global)\\./", "")
  chat = {
    Effect = "Allow"
    Action = ["bedrock:InvokeModel", "bedrock:InvokeModelWithResponseStream"]
    Resource = [
      "arn:aws:bedrock:*::foundation-model/${local.chat_model_name}",
      "arn:aws:bedrock:${var.region}:*:inference-profile/${var.chat_model}",
    ]
  }
  files = {
    Effect   = "Allow"
    Action   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
    Resource = "${var.bucket_arn}/*"
  }

  permissions = {
    knowledge-api    = [local.tunnel, local.embeddings, local.files]
    knowledge-worker = [local.tunnel, local.embeddings]
    triage-service   = [local.tunnel, local.chat]
  }
}

resource "aws_iam_role" "service" {
  for_each           = local.permissions
  name               = "${var.name}-${each.key}"
  assume_role_policy = data.aws_iam_policy_document.assume.json
}

resource "aws_iam_role_policy" "service" {
  for_each = local.permissions
  name     = "service"
  role     = aws_iam_role.service[each.key].id
  policy   = jsonencode({ Version = "2012-10-17", Statement = each.value })
}
