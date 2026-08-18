variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

# Nếu bạn không sở hữu domain thật, để trống 2 biến dưới — Phase 5 vẫn
# chạy đầy đủ S3 + CloudFront, chỉ bỏ qua bước gắn Route 53.
variable "hosted_zone_id" {
  description = "Route 53 Hosted Zone ID — để trống nếu không có domain"
  type        = string
  default     = ""
}

variable "domain_name" {
  description = "Subdomain muốn trỏ tới CloudFront, ví dụ travelhub.example.com"
  type        = string
  default     = ""
}

variable "acm_certificate_arn" {
  description = "ACM cert ARN cho domain_name — BẮT BUỘC ở us-east-1 (yêu cầu riêng của CloudFront), để trống nếu không dùng custom domain"
  type        = string
  default     = ""
}

locals {
  manage_dns = var.hosted_zone_id != "" && var.domain_name != ""
}
