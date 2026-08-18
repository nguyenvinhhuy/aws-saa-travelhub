data "aws_vpc" "main" {
  filter {
    name   = "tag:Name"
    values = ["${var.project_name}-vpc"]
  }
}

data "aws_subnets" "private" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.main.id]
  }

  tags = {
    Tier = "private"
  }
}

# SG của ASG (Phase 2) — nếu Phase 2 chưa apply, đặt enable_asg_access=false
# để bỏ qua rule này (tránh lỗi "no matching security group").
data "aws_security_groups" "asg" {
  count = var.enable_asg_access ? 1 : 0

  filter {
    name   = "group-name"
    values = ["${var.project_name}-asg-sg"]
  }

  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.main.id]
  }
}
