output "cluster" {
  value = module.ecs.cluster
}

output "registry" {
  value = module.ecr.registry
}

output "api_key_secret_arn" {
  value = module.secrets.api_key_arn
}
