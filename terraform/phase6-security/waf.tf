resource "aws_wafv2_web_acl" "app" {
  name        = "${var.project_name}-web-acl"
  description = "AWS Managed Rules Core Rule Set — chặn OWASP Top 10 phổ biến"
  scope       = "REGIONAL"

  default_action {
    allow {}
  }

  rule {
    name     = "AWS-CommonRuleSet"
    priority = 1

    override_action {
      none {}
    }

    statement {
      managed_rule_group_statement {
        name        = "AWSManagedRulesCommonRuleSet"
        vendor_name = "AWS"
      }
    }

    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "${var.project_name}-common-rule-set"
      sampled_requests_enabled   = true
    }
  }

  visibility_config {
    cloudwatch_metrics_enabled = true
    metric_name                = "${var.project_name}-web-acl"
    sampled_requests_enabled   = true
  }

  tags = {
    Name = "${var.project_name}-web-acl"
  }
}

data "aws_lb" "app" {
  count = var.enable_waf_on_alb ? 1 : 0
  name  = "${var.project_name}-alb"
}

resource "aws_wafv2_web_acl_association" "alb" {
  count        = var.enable_waf_on_alb ? 1 : 0
  resource_arn = data.aws_lb.app[0].arn
  web_acl_arn  = aws_wafv2_web_acl.app.arn
}
