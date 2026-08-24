Trong các dự án Production thực tế quy mô vừa và lớn, Cách 2 (Sử dụng tệp Inventory động/Tách rời thông qua CI/CD 
pipeline) là cách được sử dụng phổ biến nhất và đây cũng chính là Best Practice (Thực hành tốt nhất) được cả HashiCorp 
và Red Hat khuyến nghị.

Trong môi trường Production doanh nghiệp, quy trình chuẩn được thiết lập tách biệt hoàn toàn thông qua một công cụ điều 
phối (Orchestrator) như GitLab CI, GitHub Actions, Jenkins, hoặc Spacelift.

Quy trình hoạt động (Sequential Pipeline):
1. Giai đoạn 1 (Terraform): Pipeline chạy lệnh terraform apply để tạo hạ tầng. Khi hoàn tất, nó sẽ lưu thông tin IP/tài 
nguyên vào file trạng thái từ xa (Remote State) hoặc xuất ra terraform output -json.
2. Giai đoạn trung gian (Dynamic Inventory): Ansible sử dụng các plugin chính thức (như aws_ec2, azure_rm) để truy vấn 
trực tiếp vào Cloud, hoặc sử dụng plugin cloud.terraform để đọc thẳng từ file State của Terraform để lấy danh sách IP 
mới nhất.
3. Giai đoạn 2 (Ansible): Pipeline kích hoạt bước tiếp theo chạy ansible-playbook dựa trên danh sách máy chủ vừa quét 
được.

Tại sao đây là Best Practice?
1. Decoupling (Tách biệt trách nhiệm): Giúp mã nguồn Terraform sạch sẽ, chỉ lo phần hạ tầng. Nếu Ansible chạy lỗi (ví 
dụ: mất mạng tạm thời khi cài gói phần mềm), nó không làm hỏng hoặc kẹt trạng thái (State) của Terraform.
2. Bảo mật tối đa: Terraform cần quyền tạo phần cứng (Admin Cloud), trong khi Ansible chỉ cần quyền SSH vào máy. Tách 
riêng giúp bạn phân rã quyền hạn (Least Privilege) cho các tài khoản chạy CI/CD một cách an toàn.
3. Dễ Debug: Khi xảy ra lỗi, kỹ sư DevOps biết ngay lỗi nằm ở bước tạo máy (Terraform) hay bước cấu hình phần mềm 
(Ansible).