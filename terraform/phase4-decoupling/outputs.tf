output "orders_queue_url" {
  value = aws_sqs_queue.orders.id
}

output "orders_dlq_url" {
  value = aws_sqs_queue.orders_dlq.id
}

output "sns_topic_arn" {
  value = aws_sns_topic.notifications.arn
}

output "lambda_function_name" {
  value = aws_lambda_function.order_processor.function_name
}

output "lambda_alias_arn" {
  description = "Alias có SnapStart — event source mapping trỏ vào đây, không phải $LATEST"
  value       = aws_lambda_alias.live.arn
}
