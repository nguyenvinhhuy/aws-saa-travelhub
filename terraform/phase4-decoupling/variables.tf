variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "alert_email" {
  description = "Email nhận thông báo SNS + là địa chỉ gửi SES (cần verify sau khi apply)"
  type        = string
}
