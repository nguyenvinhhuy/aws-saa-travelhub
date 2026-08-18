resource "aws_iam_role" "lambda_exec" {
  name = "${var.project_name}-order-processor-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "lambda.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "lambda_basic_logs" {
  role       = aws_iam_role.lambda_exec.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole"
}

# Least-privilege: chỉ đúng 3 action cần cho SQS consumer, không dùng managed
# policy rộng như AWSLambdaSQSQueueExecutionRole.
resource "aws_iam_role_policy" "lambda_sqs" {
  name = "${var.project_name}-lambda-sqs-policy"
  role = aws_iam_role.lambda_exec.name

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = [
        "sqs:ReceiveMessage",
        "sqs:DeleteMessage",
        "sqs:GetQueueAttributes",
      ]
      Resource = aws_sqs_queue.orders.arn
    }]
  })
}

resource "aws_iam_role_policy" "lambda_sns" {
  name = "${var.project_name}-lambda-sns-policy"
  role = aws_iam_role.lambda_exec.name

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = "sns:Publish"
      Resource = aws_sns_topic.notifications.arn
    }]
  })
}

# Jar phải build sẵn TRƯỚC khi terraform apply — Terraform không tự chạy Maven.
# cd lambda_src && mvn clean package
# Ra file: lambda_src/target/order-processor-1.0.0-aws.jar (classifier "aws"
# trong pom.xml = bản đã shade toàn bộ dependency, khác jar thường không chạy
# được trên Lambda).
locals {
  lambda_jar_path = "${path.module}/lambda_src/target/order-processor-1.0.0-aws.jar"
}

resource "aws_lambda_function" "order_processor" {
  function_name = "${var.project_name}-order-processor"
  role          = aws_iam_role.lambda_exec.arn
  handler       = "org.springframework.cloud.function.adapter.aws.FunctionInvoker::handleRequest"
  runtime       = "java25"

  filename         = local.lambda_jar_path
  source_code_hash = filebase64sha256(local.lambda_jar_path)

  # Spring context nặng hơn Python nhiều — 512MB là mức tối thiểu hợp lý,
  # thấp hơn dễ bị OOM hoặc timeout lúc khởi tạo.
  memory_size = 512
  timeout     = 30

  environment {
    variables = {
      SNS_TOPIC_ARN = aws_sns_topic.notifications.arn
    }
  }

  # SnapStart CHỈ áp dụng cho published version, không áp dụng cho $LATEST —
  # bắt buộc publish = true, và invoker (event source mapping) phải trỏ vào
  # alias/published version, không trỏ thẳng vào function $LATEST.
  publish = true

  snap_start {
    apply_on = "PublishedVersions"
  }
}

# Alias luôn trỏ vào bản mới nhất đã publish — event source mapping gọi qua
# alias này để chắc chắn luôn dùng bản có SnapStart, không vô tình rơi về $LATEST.
resource "aws_lambda_alias" "live" {
  name             = "live"
  function_name    = aws_lambda_function.order_processor.function_name
  function_version = aws_lambda_function.order_processor.version
}

resource "aws_lambda_event_source_mapping" "sqs_trigger" {
  event_source_arn = aws_sqs_queue.orders.arn
  function_name    = aws_lambda_alias.live.arn
  batch_size       = 5
}
