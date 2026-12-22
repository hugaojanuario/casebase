variable "datadog_site" {
  description = "Datadog site of the account, for example datadoghq.com or us5.datadoghq.com"
  type        = string
  default     = "datadoghq.com"
}

variable "env" {
  description = "Value of the env tag to watch"
  type        = string
  default     = "demo"
}

variable "notify" {
  description = "Who receives the alerts, as a Datadog handle such as @slack-support"
  type        = string
  default     = ""
}

variable "daily_llm_budget_usd" {
  description = "Alert when models cost more than this in 24 hours"
  type        = number
  default     = 2
}
