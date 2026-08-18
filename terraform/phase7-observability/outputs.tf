output "dashboard_name" {
  value = aws_cloudwatch_dashboard.main.dashboard_name
}

output "cloudtrail_bucket" {
  value = aws_s3_bucket.trail_logs.id
}

output "ops_alerts_topic_arn" {
  value = aws_sns_topic.ops_alerts.arn
}
