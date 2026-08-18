# Site tĩnh ở region phụ — dùng làm target SECONDARY cho Route 53 failover
# routing khi ALB (region chính) unhealthy. Chỉ là trang "đang bảo trì",
# không có dữ liệu nhạy cảm nên public read là chấp nhận được ở đây.

resource "aws_s3_bucket" "dr_site" {
  provider = aws.dr
  bucket   = "${var.project_name}-dr-site-${data.aws_caller_identity.current.account_id}"

  tags = {
    Name = "${var.project_name}-dr-site"
  }
}

data "aws_caller_identity" "current" {}

resource "aws_s3_bucket_public_access_block" "dr_site" {
  provider = aws.dr
  bucket   = aws_s3_bucket.dr_site.id

  block_public_acls       = false
  block_public_policy     = false
  ignore_public_acls      = false
  restrict_public_buckets = false
}

resource "aws_s3_bucket_website_configuration" "dr_site" {
  provider = aws.dr
  bucket   = aws_s3_bucket.dr_site.id

  index_document {
    suffix = "index.html"
  }
}

resource "aws_s3_bucket_policy" "dr_site_public_read" {
  provider = aws.dr
  bucket   = aws_s3_bucket.dr_site.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "PublicReadGetObject"
      Effect    = "Allow"
      Principal = "*"
      Action    = "s3:GetObject"
      Resource  = "${aws_s3_bucket.dr_site.arn}/*"
    }]
  })

  depends_on = [aws_s3_bucket_public_access_block.dr_site]
}

resource "aws_s3_object" "dr_site_index" {
  provider     = aws.dr
  bucket       = aws_s3_bucket.dr_site.id
  key          = "index.html"
  content_type = "text/html"

  content = <<-HTML
    <!DOCTYPE html>
    <html lang="vi">
    <head><meta charset="UTF-8"><title>TravelHub - Bao tri</title></head>
    <body>
      <h1>TravelHub dang bao tri</h1>
      <p>He thong chinh tam thoi khong kha dung. Vui long quay lai sau.</p>
    </body>
    </html>
  HTML
}
