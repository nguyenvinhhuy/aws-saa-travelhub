output "alb_dns_name" {
  value = aws_lb.app.dns_name
}

output "asg_name" {
  value = aws_autoscaling_group.app.name
}

output "deploy_artifacts_bucket" {
  value = aws_s3_bucket.deploy_artifacts.id
}

output "github_actions_deploy_role_arn" {
  value = aws_iam_role.github_actions_deploy.arn
}

output "codedeploy_app_name" {
  value = aws_codedeploy_app.backend.name
}

output "codedeploy_deployment_group_name" {
  value = aws_codedeploy_deployment_group.backend.deployment_group_name
}
