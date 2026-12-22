locals {
  runbooks = "https://github.com/hugaojanuario/casebase/blob/main/docs/runbooks"
  tags     = ["project:casebase", "env:${var.env}", "managed_by:terraform"]

  monitors = {
    error-rate = {
      name     = "High error rate in {{service.name}}"
      type     = "query alert"
      query    = "sum(last_5m):sum:trace.servlet.request.errors{env:${var.env}} by {service}.as_count() / sum:trace.servlet.request.hits{env:${var.env}} by {service}.as_count() > 0.05"
      critical = 0.05
      warning  = 0.02
      message  = "More than 5% of the requests to {{service.name}} failed in the last 5 minutes."
    }
    consumer-lag = {
      name     = "Kafka consumer {{consumer_group.name}} is falling behind"
      type     = "query alert"
      query    = "min(last_15m):sum:kafka.consumer_lag{service:casebase} by {consumer_group} > 500"
      critical = 500
      warning  = 200
      message  = "{{consumer_group.name}} stayed more than 500 messages behind for 15 minutes. Expected during an import; a problem at any other time."
    }
    dead-letters = {
      name     = "Dead letter in {{topic.name}}"
      type     = "query alert"
      query    = "sum(last_5m):sum:casebase.dlq{env:${var.env}} by {topic}.as_count() > 0"
      critical = 0
      warning  = null
      message  = "A message from {{topic.name}} failed after every retry."
    }
    triage-latency = {
      name     = "Triage is slow"
      type     = "query alert"
      query    = "avg(last_15m):avg:casebase.triage.95percentile{env:${var.env},cached:false} > 60000"
      critical = 60000
      warning  = 45000
      message  = "The p95 of the triage passed one minute."
    }
    llm-cost = {
      name     = "Daily cost of language models"
      type     = "query alert"
      query    = "sum(last_1d):sum:casebase.llm.cost{env:${var.env}}.as_count() > ${var.daily_llm_budget_usd}"
      critical = var.daily_llm_budget_usd
      warning  = var.daily_llm_budget_usd * 0.8
      message  = "Models cost more than US$ ${var.daily_llm_budget_usd} in 24 hours."
    }
  }
}

resource "datadog_monitor" "this" {
  for_each = local.monitors

  name    = "[casebase] ${each.value.name}"
  type    = each.value.type
  query   = each.value.query
  message = "${each.value.message}\n\nRunbook: ${local.runbooks}/${each.key}.md ${var.notify}"
  tags    = local.tags

  monitor_thresholds {
    critical = each.value.critical
    warning  = each.value.warning
  }

  on_missing_data     = "default"
  require_full_window = false
}
