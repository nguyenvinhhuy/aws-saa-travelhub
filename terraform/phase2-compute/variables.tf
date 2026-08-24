variable "aws_region" {
  type    = string
  default = "ap-southeast-1"
}

variable "project_name" {
  type    = string
  default = "travelhub"
}

variable "instance_type" {
  description = "t3.micro để nằm trong free tier (750h/tháng toàn account)"
  type        = string
  default     = "t3.micro"
}

variable "min_size" {
  type    = number
  default = 1
}

variable "max_size" {
  type    = number
  default = 3
}

variable "desired_capacity" {
  type    = number
  default = 2
}

variable "health_check_path" {
  type    = string
  default = "/actuator/health"
}

variable "cpu_target_value" {
  description = "Target CPU % cho scaling policy (target tracking)"
  type        = number
  default     = 50
}

variable "github_repo" {
  description = "\"owner/repo\" của GitHub repo chứa code — GitHub Actions chỉ được assume role deploy nếu chạy từ đúng repo này (OIDC trust condition)"
  type        = string
}
