data "aws_db_instance" "main" {
  count                  = var.enable_rds_backup ? 1 : 0
  db_instance_identifier = "${var.project_name}-db"
}

resource "aws_iam_role" "backup" {
  count = var.enable_rds_backup ? 1 : 0
  name  = "${var.project_name}-backup-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "backup.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "backup" {
  count      = var.enable_rds_backup ? 1 : 0
  role       = aws_iam_role.backup[0].name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSBackupServiceRolePolicyForBackup"
}

resource "aws_backup_vault" "main" {
  count = var.enable_rds_backup ? 1 : 0
  name  = "${var.project_name}-backup-vault"
}

resource "aws_backup_plan" "daily" {
  count = var.enable_rds_backup ? 1 : 0
  name  = "${var.project_name}-daily-backup"

  rule {
    rule_name         = "daily"
    target_vault_name = aws_backup_vault.main[0].name
    schedule          = "cron(0 3 * * ? *)"

    lifecycle {
      delete_after = 7
    }
  }
}

resource "aws_backup_selection" "rds" {
  count        = var.enable_rds_backup ? 1 : 0
  name         = "${var.project_name}-rds-selection"
  plan_id      = aws_backup_plan.daily[0].id
  iam_role_arn = aws_iam_role.backup[0].arn
  resources    = [data.aws_db_instance.main[0].db_instance_arn]
}
