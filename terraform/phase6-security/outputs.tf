output "kms_key_arn" {
  value = aws_kms_key.app.arn
}

output "secret_arn" {
  value = aws_secretsmanager_secret.app_api_key.arn
}

output "web_acl_arn" {
  value = aws_wafv2_web_acl.app.arn
}
