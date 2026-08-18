variable "aws_region" {
  description = "Region để tạo budget (Budgets là dịch vụ global nhưng provider vẫn cần region)"
  type        = string
  default     = "ap-southeast-1"
}

variable "alert_email" {
  description = "Email nhận cảnh báo chi phí"
  type        = string
}

variable "monthly_budget_limit" {
  description = "Ngưỡng chi phí tối đa dự kiến mỗi tháng (USD)"
  type        = number
  default     = 10
}

variable "warning_threshold_usd" {
  description = "Ngưỡng cảnh báo sớm (USD) — báo trước khi chạm limit"
  type        = number
  default     = 5
}
