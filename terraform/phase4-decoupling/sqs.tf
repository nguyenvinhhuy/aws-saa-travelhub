# DLQ để bắt message xử lý fail liên tục — pattern decoupling SAA-C03 hay
# hỏi: "làm sao không mất message khi consumer downstream lỗi".

resource "aws_sqs_queue" "orders_dlq" {
  name                      = "${var.project_name}-orders-dlq"
  message_retention_seconds = 1209600 # 14 ngày
}

resource "aws_sqs_queue" "orders" {
  name                       = "${var.project_name}-orders"
  visibility_timeout_seconds = 30

  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.orders_dlq.arn
    maxReceiveCount      = 3
  })

  tags = {
    Name = "${var.project_name}-orders"
  }
}
