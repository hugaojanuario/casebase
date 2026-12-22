resource "datadog_dashboard" "overview" {
  title       = "[casebase] Overview"
  description = "Is the system working?"
  layout_type = "ordered"
  reflow_type = "auto"

  template_variable {
    name     = "env"
    prefix   = "env"
    defaults = [var.env]
  }

  widget {
    timeseries_definition {
      title = "Requests by service"

      request {
        q            = "sum:trace.servlet.request.hits{$env} by {service}.as_rate()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Errors by service"

      request {
        q            = "sum:trace.servlet.request.errors{$env} by {service}.as_count()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Search p95 (ms)"

      request {
        q            = "avg:casebase.search.95percentile{$env} by {mode}"
        display_type = "line"
      }
    }
  }

  widget {
    service_level_objective_definition {
      title             = "Searches below 300 ms"
      slo_id            = datadog_service_level_objective.search_latency.id
      view_type         = "detail"
      view_mode         = "overall"
      time_windows      = ["7d", "30d"]
      show_error_budget = true
    }
  }

  widget {
    timeseries_definition {
      title = "Heap used"

      request {
        q            = "sum:jvm.memory.used{$env,area:heap} by {service}"
        display_type = "line"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Database connections in use"

      request {
        q            = "avg:hikaricp.connections.active{$env} by {service}"
        display_type = "line"
      }
    }
  }
}

resource "datadog_dashboard" "kafka" {
  title       = "[casebase] Kafka"
  description = "Is the work in the background keeping up?"
  layout_type = "ordered"
  reflow_type = "auto"

  template_variable {
    name     = "env"
    prefix   = "env"
    defaults = [var.env]
  }

  widget {
    timeseries_definition {
      title = "Consumer lag"

      request {
        q            = "sum:kafka.consumer_lag{service:casebase} by {consumer_group}"
        display_type = "line"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Messages processed"

      request {
        q            = "sum:spring.kafka.listener.count{$env} by {name}.as_rate()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Processing time p95 (ms)"

      request {
        q            = "avg:spring.kafka.listener.95percentile{$env} by {name}"
        display_type = "line"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Dead letters"

      request {
        q            = "sum:casebase.dlq{$env} by {topic}.as_count()"
        display_type = "bars"
      }
    }
  }
}

resource "datadog_dashboard" "ai" {
  title       = "[casebase] AI"
  description = "How fast, how expensive and how often does the model answer?"
  layout_type = "ordered"
  reflow_type = "auto"

  template_variable {
    name     = "env"
    prefix   = "env"
    defaults = [var.env]
  }

  widget {
    timeseries_definition {
      title = "Triage p50 and p95 (ms)"

      request {
        q            = "avg:casebase.triage.median{$env} by {model}"
        display_type = "line"
      }

      request {
        q            = "avg:casebase.triage.95percentile{$env} by {model}"
        display_type = "line"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Triages with and without the model"

      request {
        q            = "sum:casebase.triage.count{$env} by {degraded}.as_count()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Tokens"

      request {
        q            = "sum:casebase.llm.tokens{$env} by {type,model}.as_count()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Cost (USD)"

      request {
        q            = "sum:casebase.llm.cost{$env} by {model}.as_count()"
        display_type = "bars"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Cache hit rate"

      request {
        q            = "sum:casebase.cache{$env,result:hit} by {cache}.as_count() / sum:casebase.cache{$env} by {cache}.as_count()"
        display_type = "line"
      }
    }
  }

  widget {
    timeseries_definition {
      title = "Circuit breaker failure rate"

      request {
        q            = "avg:resilience4j.circuitbreaker.failure.rate{$env} by {name}"
        display_type = "line"
      }
    }
  }
}
