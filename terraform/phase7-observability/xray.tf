# Chỉ gắn quyền IAM để Lambda (Phase 4) được phép gửi trace tới X-Ray.
# Việc BẬT tracing thật (tracing_config { mode = "Active" }) phải thêm vào
# đúng resource aws_lambda_function ở Phase 4 — xem README.md.

data "aws_iam_role" "lambda_order_processor" {
  count = var.enable_xray_on_lambda ? 1 : 0
  name  = "${var.project_name}-order-processor-role"
}

resource "aws_iam_role_policy_attachment" "lambda_xray" {
  count      = var.enable_xray_on_lambda ? 1 : 0
  role       = data.aws_iam_role.lambda_order_processor[0].name
  policy_arn = "arn:aws:iam::aws:policy/AWSXRayDaemonWriteAccess"
}
