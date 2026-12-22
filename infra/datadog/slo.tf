resource "datadog_service_level_objective" "search_latency" {
  name        = "[casebase] Case search below 300 ms"
  type        = "metric"
  description = "99% of the case searches answer in less than 300 ms."
  tags        = local.tags

  query {
    numerator   = "sum:casebase.search.count{env:${var.env},in_target:true}.as_count()"
    denominator = "sum:casebase.search.count{env:${var.env}}.as_count()"
  }

  thresholds {
    timeframe = "30d"
    target    = 99
    warning   = 99.5
  }
}

resource "datadog_monitor" "search_slo_burn" {
  name    = "[casebase] Search SLO is burning its error budget"
  type    = "slo alert"
  query   = "burn_rate(\"${datadog_service_level_objective.search_latency.id}\").over(\"30d\").long_window(\"1h\").short_window(\"5m\") > 14.4"
  message = "At this rate the monthly budget of slow searches ends in two days.\n\nRunbook: ${local.runbooks}/search-slo.md ${var.notify}"
  tags    = local.tags

  monitor_thresholds {
    critical = 14.4
  }
}
