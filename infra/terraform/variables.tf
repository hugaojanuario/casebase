variable "region" {
  type    = string
  default = "us-east-1"
}

variable "env" {
  type    = string
  default = "demo"
}

variable "image_tag" {
  description = "Tag of the service images in ECR"
  type        = string
  default     = "latest"
}

variable "chat_model" {
  description = "Bedrock model or inference profile used by the triage"
  type        = string
}

variable "chat_model_prices" {
  description = "US dollars per million tokens, from the Bedrock price page"
  type = object({
    input  = number
    output = number
  })
  default = { input = 0, output = 0 }
}

variable "embedding_model" {
  type    = string
  default = "amazon.titan-embed-text-v2:0"
}

variable "datadog_api_key_secret_arn" {
  description = "Secrets Manager secret with the Datadog API key. Empty runs without Datadog"
  type        = string
  default     = ""
}

variable "datadog_site" {
  type    = string
  default = "datadoghq.com"
}
