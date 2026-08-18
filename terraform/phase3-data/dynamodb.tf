# Session/cart store — pay-per-request nên gần như $0 ở quy mô học tập,
# và always-free-tier 25GB/25 WCU-RCU nếu dùng PROVISIONED thay vào.

resource "aws_dynamodb_table" "sessions" {
  name         = "${var.project_name}-sessions"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "session_id"

  attribute {
    name = "session_id"
    type = "S"
  }

  ttl {
    attribute_name = "expires_at"
    enabled        = true
  }

  tags = {
    Name = "${var.project_name}-sessions"
  }
}
