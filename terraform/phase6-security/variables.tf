variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "enable_waf_on_alb" {
  description = "Gắn WAF vào ALB của Phase 2 — chỉ bật nếu Phase 2 đã apply"
  type        = bool
  default     = false
}
