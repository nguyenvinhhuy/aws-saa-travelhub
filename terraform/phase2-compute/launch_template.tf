locals {
  user_data = <<-EOF
    #!/bin/bash
    dnf install -y httpd
    systemctl enable httpd
    INSTANCE_ID=$(curl -s http://169.254.169.254/latest/meta-data/instance-id)
    AZ=$(curl -s http://169.254.169.254/latest/meta-data/placement/availability-zone)
    cat > /var/www/html/index.html <<HTML
    <h1>TravelHub - Phase 2</h1>
    <p>Instance: $INSTANCE_ID</p>
    <p>AZ: $AZ</p>
    HTML
    systemctl start httpd
  EOF
}

resource "aws_launch_template" "app" {
  name_prefix   = "${var.project_name}-lt-"
  image_id      = data.aws_ami.al2023.id
  instance_type = var.instance_type

  iam_instance_profile {
    name = aws_iam_instance_profile.ec2_ssm.name
  }

  network_interfaces {
    security_groups             = [aws_security_group.asg.id]
    associate_public_ip_address = false
  }

  # NAT instance của Phase 1 (enable_nat_instance=true) cần đang chạy để
  # instance ở private subnet cài được httpd (dnf cần internet) và SSM
  # Session Manager kết nối được ra ngoài.
  user_data = base64encode(local.user_data)

  tag_specifications {
    resource_type = "instance"
    tags = {
      Name = "${var.project_name}-app"
    }
  }
}
