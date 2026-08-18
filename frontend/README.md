# TravelHub Frontend

React (Vite) — build ra static file, deploy lên S3 + CloudFront dựng ở
[terraform/phase5-edge](../terraform/phase5-edge).

**Chưa có code** — placeholder thư mục.

Khi build xong, upload nội dung `dist/` vào bucket
`travelhub-frontend-<account-id>` (thay cho `site/index.html` demo hiện
tại trong Phase 5), rồi invalidate CloudFront cache.
