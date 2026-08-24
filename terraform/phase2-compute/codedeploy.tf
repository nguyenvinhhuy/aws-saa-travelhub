# CI/CD: GitHub Actions build jar -> upload lên S3 -> trigger CodeDeploy. CodeDeploy (không phải Docker/ECS) vì backend
# chạy thẳng trên EC2/ASG — CodeDeploy deploy free cho EC2 (không tính phí thêm), và tự động deploy vào instance mới khi
# ASG scale-out (qua lifecycle hook nó tự quản lý), việc mà tự động hoá SSM đơn thuần không làm được.

resource "aws_s3_bucket" "deploy_artifacts" {
  bucket = "${var.project_name}-deploy-artifacts-${data.aws_caller_identity.current.account_id}"
}

resource "aws_s3_bucket_versioning" "deploy_artifacts" {
  bucket = aws_s3_bucket.deploy_artifacts.id
  versioning_configuration {
    status = "Enabled"
  }
}

# --- CodeDeploy service role (CodeDeploy service dùng để gọi EC2/ASG API) ---

resource "aws_iam_role" "codedeploy_service" {
  name = "${var.project_name}-codedeploy-service-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "codedeploy.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "codedeploy_service" {
  role       = aws_iam_role.codedeploy_service.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSCodeDeployRole"
}

# --- CodeDeploy app + deployment group, gắn thẳng vào ASG hiện có ---

resource "aws_codedeploy_app" "backend" {
  name             = "${var.project_name}-backend"
  compute_platform = "Server"
}

resource "aws_codedeploy_deployment_group" "backend" {
  app_name              = aws_codedeploy_app.backend.name
  deployment_group_name = "${var.project_name}-backend-dg"
  service_role_arn      = aws_iam_role.codedeploy_service.arn

  # Rolling từng instance 1 lần — ASG desired_capacity=2 nên luôn còn 1 instance phục vụ traffic trong lúc deploy
  # instance kia.
  deployment_config_name = "CodeDeployDefault.OneAtATime"

  autoscaling_groups = [aws_autoscaling_group.app.name]

  deployment_style {
    deployment_type   = "IN_PLACE"
    deployment_option = "WITHOUT_TRAFFIC_CONTROL"
  }

  # Không gỡ instance khỏi ALB target group trước khi deploy (WITHOUT_TRAFFIC_CONTROL, cần thêm load_balancer_info +
  # phối hợp target group mới làm được điều đó) — nên có 1 khoảng ngắn ALB có thể route vào instance đang restart, tới
  # khi health check fail rồi tự phục hồi khi app start lại xong. Chấp nhận được cho quy mô học tập/portfolio.
  auto_rollback_configuration {
    enabled = true
    events  = ["DEPLOYMENT_FAILURE"]
  }

  # Rollback thêm theo tín hiệu CloudWatch thật (không chỉ dựa vào exit code của validate_service.sh) — bắt được
  # trường hợp app start được nhưng traffic thật đang lỗi cao.
  alarm_configuration {
    enabled = true
    alarms  = [aws_cloudwatch_metric_alarm.target_unhealthy.alarm_name, aws_cloudwatch_metric_alarm.alb_5xx.alarm_name]
  }
}

# --- CloudWatch alarm cho alarm_configuration ở trên ---

resource "aws_cloudwatch_metric_alarm" "target_unhealthy" {
  alarm_name          = "${var.project_name}-target-unhealthy"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  period              = 60
  namespace           = "AWS/ApplicationELB"
  metric_name         = "UnHealthyHostCount"
  statistic           = "Average"
  threshold           = 0

  dimensions = {
    LoadBalancer = aws_lb.app.arn_suffix
    TargetGroup  = aws_lb_target_group.app.arn_suffix
  }
}

resource "aws_cloudwatch_metric_alarm" "alb_5xx" {
  alarm_name          = "${var.project_name}-alb-5xx"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  period              = 60
  namespace           = "AWS/ApplicationELB"
  metric_name         = "HTTPCode_Target_5XX_Count"
  statistic           = "Sum"
  threshold           = 5

  dimensions = {
    LoadBalancer = aws_lb.app.arn_suffix
    TargetGroup  = aws_lb_target_group.app.arn_suffix
  }
}

# --- EC2 instance role: thêm quyền đọc bucket deploy artifact cho CodeDeploy agent ---

resource "aws_iam_role_policy" "codedeploy_agent_s3_read" {
  name = "${var.project_name}-codedeploy-agent-s3-read"
  role = aws_iam_role.ec2_ssm.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:GetObjectVersion"]
        Resource = "${aws_s3_bucket.deploy_artifacts.arn}/*"
      },
      {
        Effect   = "Allow"
        Action   = "s3:ListBucket"
        Resource = aws_s3_bucket.deploy_artifacts.arn
      },
    ]
  })
}

# --- GitHub Actions OIDC: cho phép workflow assume role mà không cần access key dài hạn ---

resource "aws_iam_openid_connect_provider" "github" {
  url            = "https://token.actions.githubusercontent.com"
  client_id_list = ["sts.amazonaws.com"]
  # AWS xác thực OIDC provider của GitHub bằng CA store riêng, không thật sự dùng thumbprint này — vẫn phải khai vì
  # Terraform/API bắt buộc có giá trị.
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1"]
}

resource "aws_iam_role" "github_actions_deploy" {
  name = "${var.project_name}-github-actions-deploy"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Federated = aws_iam_openid_connect_provider.github.arn }
      Action    = "sts:AssumeRoleWithWebIdentity"
      Condition = {
        StringEquals = {
          "token.actions.githubusercontent.com:aud" = "sts.amazonaws.com"
          # Job phải khai "environment: production" — GitHub chỉ set claim này khi job thật sự chạy trong
          # environment đó, nên PR/branch khác (không có environment) không lấy được token khớp điều kiện này.
          "token.actions.githubusercontent.com:sub" = "repo:${var.github_repo}:environment:production"
        }
      }
    }]
  })
}

resource "aws_iam_role_policy" "github_actions_deploy" {
  name = "${var.project_name}-github-actions-deploy"
  role = aws_iam_role.github_actions_deploy.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = "s3:PutObject"
        Resource = "${aws_s3_bucket.deploy_artifacts.arn}/*"
      },
      {
        Effect = "Allow"
        Action = [
          "codedeploy:CreateDeployment",
          "codedeploy:GetApplication",
          "codedeploy:GetDeployment",
          "codedeploy:GetDeploymentConfig",
          "codedeploy:RegisterApplicationRevision",
        ]
        Resource = [
          aws_codedeploy_app.backend.arn,
          aws_codedeploy_deployment_group.backend.arn,
          "arn:aws:codedeploy:${var.aws_region}:${data.aws_caller_identity.current.account_id}:deploymentconfig:*",
        ]
      },
      {
        # Post-deploy smoke test tra DNS của ALB — DescribeLoadBalancers không hỗ trợ resource-level permission,
        # AWS bắt buộc Resource = "*" cho action Describe/List này (giống ec2:Describe*, xem phase6-security/iam.tf).
        Effect   = "Allow"
        Action   = "elasticloadbalancing:DescribeLoadBalancers"
        Resource = "*"
      },
    ]
  })
}
