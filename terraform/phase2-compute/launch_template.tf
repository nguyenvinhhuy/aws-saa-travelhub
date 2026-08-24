locals {
  # Chuẩn bị runtime (Java, systemd unit) + CodeDeploy agent — jar thật deploy qua GitHub Actions -> S3 -> CodeDeploy
  # (xem backend/README.md), không nằm trong user_data này (user_data chỉ chạy 1 lần lúc launch, không phải mỗi lần
  # deploy).
  user_data = <<-EOF
    #!/bin/bash
    dnf install -y java-25-amazon-corretto-headless

    mkdir -p /opt/travelhub
    touch /etc/travelhub-backend.env

    cat > /etc/systemd/system/travelhub-backend.service <<'UNIT'
    [Unit]
    Description=TravelHub backend
    After=network.target

    [Service]
    Type=simple
    EnvironmentFile=/etc/travelhub-backend.env
    ExecStart=/usr/bin/java -jar /opt/travelhub/backend.jar
    Restart=on-failure
    RestartSec=5

    [Install]
    WantedBy=multi-user.target
    UNIT

    systemctl daemon-reload
    systemctl enable travelhub-backend

    # CodeDeploy agent — nhận lệnh deploy từ CodeDeploy service, chạy hook trong appspec.yml.
    cd /home/ec2-user
    wget https://aws-codedeploy-${var.aws_region}.s3.${var.aws_region}.amazonaws.com/latestv2/install
    chmod +x ./install
    ./install auto
    systemctl enable codedeploy-agent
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

  # NAT instance của Phase 1 (enable_nat_instance=true) cần đang chạy để instance ở private subnet cài được Corretto
  # (dnf cần internet) và SSM Session Manager kết nối được ra ngoài.
  user_data = base64encode(local.user_data)

  tag_specifications {
    resource_type = "instance"
    tags = {
      Name = "${var.project_name}-app"
    }
  }
}
