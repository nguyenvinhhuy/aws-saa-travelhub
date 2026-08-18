# Hosted Zone ID cố định của AWS cho S3 static website endpoint theo region
# (khác hoàn toàn hosted zone của bucket bạn — đây là zone id do AWS quản lý
# để Route 53 alias trỏ vào được). Nguồn: AWS General Reference - S3 website
# endpoints. Nếu đổi dr_region sang region không có trong map, phải tự bổ
# sung giá trị tương ứng.
locals {
  s3_website_hosted_zone_ids = {
    "us-east-1"      = "Z3AQBSTGFYJSTF"
    "us-west-1"      = "Z2F56UZL2M1ACD"
    "us-west-2"      = "Z3BJ6K6RIION7M"
    "eu-central-1"   = "Z21DNDUVLTQW6Q"
    "eu-west-1"      = "Z1BKCTXD74EZPE"
    "ap-southeast-1" = "Z3O0J2DXBE1FTB"
    "ap-southeast-2" = "Z1WCIGYICN2BYD"
    "ap-northeast-1" = "Z2M4EHUR26P7ZW"
    "sa-east-1"      = "Z31GFT0UA1I2HV"
  }
}

data "aws_lb" "app" {
  count = local.manage_dns ? 1 : 0
  name  = "${var.project_name}-alb"
}

resource "aws_route53_health_check" "primary_alb" {
  count             = local.manage_dns ? 1 : 0
  fqdn              = data.aws_lb.app[0].dns_name
  port              = 80
  type              = "HTTP"
  resource_path     = "/"
  failure_threshold = 3
  request_interval  = 30

  tags = {
    Name = "${var.project_name}-primary-health-check"
  }
}

resource "aws_route53_record" "primary" {
  count           = local.manage_dns ? 1 : 0
  zone_id         = var.hosted_zone_id
  name            = var.domain_name
  type            = "A"
  set_identifier  = "primary"
  health_check_id = aws_route53_health_check.primary_alb[0].id

  failover_routing_policy {
    type = "PRIMARY"
  }

  alias {
    name                   = data.aws_lb.app[0].dns_name
    zone_id                = data.aws_lb.app[0].zone_id
    evaluate_target_health = true
  }
}

resource "aws_route53_record" "secondary" {
  count          = local.manage_dns ? 1 : 0
  zone_id        = var.hosted_zone_id
  name           = var.domain_name
  type           = "A"
  set_identifier = "secondary"

  failover_routing_policy {
    type = "SECONDARY"
  }

  # ALIAS chứ không phải CNAME — CNAME không thể tồn tại song song với
  # record A (primary) trên cùng 1 name, ALIAS thì được vì Route 53 tự
  # resolve ở tầng API, không tạo record DNS CNAME thật.
  alias {
    name                   = aws_s3_bucket_website_configuration.dr_site.website_endpoint
    zone_id                = local.s3_website_hosted_zone_ids[var.dr_region]
    evaluate_target_health = false
  }
}
