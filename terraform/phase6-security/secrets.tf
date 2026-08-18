resource "random_password" "app_api_key" {
  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "app_api_key" {
  name       = "${var.project_name}/app/api-key"
  kms_key_id = aws_kms_key.app.arn

  tags = {
    Name = "${var.project_name}-app-api-key"
  }
}

resource "aws_secretsmanager_secret_version" "app_api_key" {
  secret_id     = aws_secretsmanager_secret.app_api_key.id
  secret_string = random_password.app_api_key.result
}
