variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "dr_region" {
  description = "Region phụ cho site dự phòng — khác region chính"
  type        = string
  default     = "ap-southeast-2"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "enable_rds_backup" {
  description = "Tạo AWS Backup plan cho RDS — chỉ bật nếu Phase 3 đã apply"
  type        = bool
  default     = false
}

variable "hosted_zone_id" {
  description = "Route 53 Hosted Zone ID — để trống nếu không có domain, sẽ bỏ qua phần failover routing"
  type        = string
  default     = ""
}

variable "domain_name" {
  type    = string
  default = ""
}

variable "enable_alb_failover" {
  description = "Route 53 failover trỏ primary vào ALB Phase 2 — chỉ bật nếu Phase 2 đã apply"
  type        = bool
  default     = false
}

locals {
  manage_dns = var.hosted_zone_id != "" && var.domain_name != "" && var.enable_alb_failover
}
