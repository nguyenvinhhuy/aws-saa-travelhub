output "rds_endpoint" {
  value = aws_db_instance.main.endpoint
}

output "rds_master_secret_arn" {
  description = "Secrets Manager ARN chứa master password — xem trong Console/CLI, không log ra đây"
  value       = aws_db_instance.main.master_user_secret[0].secret_arn
}

output "dynamodb_table_name" {
  value = aws_dynamodb_table.sessions.name
}
