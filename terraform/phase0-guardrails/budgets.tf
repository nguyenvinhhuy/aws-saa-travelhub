# Budget tổng cho toàn bộ account, chạy 1 lần và giữ mãi (không destroy). 2 lớp cảnh báo: FORECASTED ở ngưỡng cảnh báo
# sớm, ACTUAL ở ngưỡng limit.

resource "aws_budgets_budget" "travelhub_monthly" {
  name         = "travelhub-monthly-cost"
  budget_type  = "COST"
  limit_amount = tostring(var.monthly_budget_limit)
  limit_unit   = "USD"
  time_unit    = "MONTHLY"

  notification {
    comparison_operator        = "GREATER_THAN"
    threshold                  = var.warning_threshold_usd
    threshold_type              = "ABSOLUTE_VALUE"
    notification_type           = "FORECASTED"
    subscriber_email_addresses  = [var.alert_email]
  }

  notification {
    comparison_operator        = "GREATER_THAN"
    threshold                  = var.monthly_budget_limit
    threshold_type              = "ABSOLUTE_VALUE"
    notification_type           = "ACTUAL"
    subscriber_email_addresses  = [var.alert_email]
  }
}
