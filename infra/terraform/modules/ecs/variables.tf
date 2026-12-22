variable "name" {
  type = string
}

variable "env" {
  type = string
}

variable "region" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "subnet_ids" {
  type = list(string)
}

variable "security_group_id" {
  type = string
}

variable "repository_urls" {
  type = map(string)
}

variable "image_tag" {
  type = string
}

variable "database" {
  type = object({
    host       = string
    secret_arn = string
  })
}

variable "api_key_secret_arn" {
  type = string
}

variable "triage_password_secret_arn" {
  type = string
}

variable "bucket" {
  type = string
}

variable "bucket_arn" {
  type = string
}

variable "chat_model" {
  type = string
}

variable "chat_model_prices" {
  type = object({
    input  = number
    output = number
  })
}

variable "embedding_model" {
  type = string
}

variable "datadog_api_key_secret_arn" {
  type = string
}

variable "datadog_site" {
  type = string
}
