# TravelHub Backend

REST API (Spring Boot, Java) — chạy trên EC2/ASG dựng ở
[terraform/phase2-compute](../terraform/phase2-compute), kết nối RDS
MySQL + DynamoDB ở [terraform/phase3-data](../terraform/phase3-data).

**Chưa có code** — placeholder thư mục, tạo khi bắt đầu viết business
logic (booking CRUD).

Khi viết, đổi `user_data` trong
[terraform/phase2-compute/launch_template.tf](../terraform/phase2-compute/launch_template.tf)
từ cài `httpd` test sang cài Java 25 + chạy jar build từ đây.
