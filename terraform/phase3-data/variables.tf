variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "db_instance_class" {
  description = "db.t3.micro — free tier 750h/tháng, Single-AZ"
  type        = string
  default     = "db.t3.micro"
}

variable "db_engine_version" {
  type    = string
  default = "8.0"
}

variable "db_allocated_storage" {
  type    = number
  default = 20
}

variable "db_name" {
  type    = string
  default = "travelhub"
}

variable "db_username" {
  type    = string
  default = "travelhub_admin"
}

# KHÔNG có biến password — dùng manage_master_user_password = true để AWS
# tự tạo/lưu password trong Secrets Manager, không đi qua Terraform state.
variable "multi_az" {
  description = "Bật Multi-AZ để thực hành (không free tier — bật thử vài giờ rồi tắt)"
  type        = bool
  default     = false
}

variable "enable_asg_access" {
  description = "Cho phép SG của ASG (Phase 2) truy cập RDS — chỉ bật nếu Phase 2 đã apply"
  type        = bool
  default     = false
}
