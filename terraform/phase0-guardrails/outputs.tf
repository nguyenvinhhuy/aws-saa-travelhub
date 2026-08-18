output "budget_name" {
  value = aws_budgets_budget.travelhub_monthly.name
}

output "budget_limit_usd" {
  value = var.monthly_budget_limit
}
