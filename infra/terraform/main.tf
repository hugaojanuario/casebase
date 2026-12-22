locals {
  name     = "casebase-${var.env}"
  services = ["knowledge-api", "knowledge-worker", "triage-service"]
}

module "network" {
  source = "./modules/network"
  name   = local.name
}

module "ecr" {
  source   = "./modules/ecr"
  services = local.services
}

module "s3" {
  source = "./modules/s3"
  name   = local.name
}

module "secrets" {
  source = "./modules/secrets"
  name   = local.name
}

module "rds" {
  source            = "./modules/rds"
  name              = local.name
  subnet_ids        = module.network.subnet_ids
  security_group_id = module.network.database_security_group_id
}

module "ecs" {
  source = "./modules/ecs"

  name              = local.name
  env               = var.env
  region            = var.region
  vpc_id            = module.network.vpc_id
  subnet_ids        = module.network.subnet_ids
  security_group_id = module.network.services_security_group_id
  repository_urls   = module.ecr.repository_urls
  image_tag         = var.image_tag

  database = {
    host       = module.rds.host
    secret_arn = module.rds.secret_arn
  }
  api_key_secret_arn         = module.secrets.api_key_arn
  triage_password_secret_arn = module.secrets.triage_password_arn
  bucket                     = module.s3.bucket
  bucket_arn                 = module.s3.bucket_arn

  chat_model        = var.chat_model
  chat_model_prices = var.chat_model_prices
  embedding_model   = var.embedding_model

  datadog_api_key_secret_arn = var.datadog_api_key_secret_arn
  datadog_site               = var.datadog_site
}
