variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "vpc_cidr" {
  type    = string
  default = "10.0.0.0/16"
}

# 2 AZ để có High Availability — đúng chủ đề Domain 1 SAA-C03
variable "availability_zones" {
  type    = list(string)
  default = ["ap-southeast-1a", "ap-southeast-1b"]
}

variable "public_subnet_cidrs" {
  type    = list(string)
  default = ["10.0.0.0/24", "10.0.1.0/24"]
}

variable "private_subnet_cidrs" {
  type    = list(string)
  default = ["10.0.10.0/24", "10.0.11.0/24"]
}

# IP của bạn để SSH vào NAT/bastion — KHÔNG mở 0.0.0.0/0 cho port 22.
# Lấy IP hiện tại: curl.exe ifconfig.me (thêm /32)
variable "my_ip_cidr" {
  description = "IP cá nhân dạng x.x.x.x/32 để cho phép SSH — bắt buộc set, không có default cố ý"
  type        = string
}

# NAT Gateway tốn ~$32/tháng, KHÔNG free tier. Mặc định tắt.
# Bật = true chỉ khi thực sự cần internet ra ngoài từ private subnet,
# và nên dùng NAT Instance (free tier) thay vì NAT Gateway.
variable "enable_nat_instance" {
  description = "Bật NAT instance (free tier t3.micro) để private subnet có internet ra ngoài"
  type        = bool
  default     = false
}

variable "nat_instance_type" {
  type    = string
  default = "t3.micro"
}
