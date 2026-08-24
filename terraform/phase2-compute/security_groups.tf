resource "aws_security_group" "alb" {
  name        = "${var.project_name}-alb-sg"
  description = "Cho phép HTTP từ internet vào ALB"
  vpc_id      = data.aws_vpc.main.id

  ingress {
    description = "HTTP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-alb-sg"
  }
}

resource "aws_security_group" "asg" {
  name        = "${var.project_name}-asg-sg"
  description = "Chỉ nhận traffic từ ALB, không mở SSH (dùng SSM Session Manager)"
  vpc_id      = data.aws_vpc.main.id

  ingress {
    description     = "HTTP từ ALB tới app Spring Boot (port 8080, không chạy bằng root)"
    from_port       = 8080
    to_port         = 8080
    protocol        = "tcp"
    security_groups = [aws_security_group.alb.id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-asg-sg"
  }
}
