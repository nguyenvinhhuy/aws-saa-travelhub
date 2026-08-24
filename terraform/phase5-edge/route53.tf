# Chỉ tạo record nếu bạn khai báo hosted_zone_id + domain_name — mặc định bỏ qua để không bắt buộc phải sở hữu domain
# khi thực hành.

resource "aws_route53_record" "frontend" {
  count   = local.manage_dns ? 1 : 0
  zone_id = var.hosted_zone_id
  name    = var.domain_name
  type    = "A"

  alias {
    name                   = aws_cloudfront_distribution.frontend.domain_name
    zone_id                = aws_cloudfront_distribution.frontend.hosted_zone_id
    evaluate_target_health = false
  }
}
