variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "alert_email" {
  type = string
}

variable "enable_asg_alarm" {
  description = "Tạo CloudWatch alarm CPU cho ASG — chỉ bật nếu Phase 2 đã apply"
  type        = bool
  default     = false
}

variable "enable_xray_on_lambda" {
  description = "Gắn quyền X-Ray cho Lambda của Phase 4 — chỉ bật nếu Phase 4 đã apply"
  type        = bool
  default     = false
}
