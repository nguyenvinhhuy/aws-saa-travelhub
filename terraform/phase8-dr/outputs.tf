output "dr_site_website_endpoint" {
  value = aws_s3_bucket_website_configuration.dr_site.website_endpoint
}

output "backup_vault_name" {
  value = var.enable_rds_backup ? aws_backup_vault.main[0].name : null
}
