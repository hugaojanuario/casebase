variable "name" {
  type = string
}

resource "random_password" "this" {
  for_each = toset(["api-key", "triage-password"])
  length   = 40
  special  = false
}

# Without a recovery window, so make up works again right after make down.
resource "aws_secretsmanager_secret" "this" {
  for_each                = random_password.this
  name                    = "${var.name}/${each.key}"
  recovery_window_in_days = 0
}

resource "aws_secretsmanager_secret_version" "this" {
  for_each      = aws_secretsmanager_secret.this
  secret_id     = each.value.id
  secret_string = random_password.this[each.key].result
}

output "api_key_arn" {
  value = aws_secretsmanager_secret_version.this["api-key"].arn
}

output "triage_password_arn" {
  value = aws_secretsmanager_secret_version.this["triage-password"].arn
}
