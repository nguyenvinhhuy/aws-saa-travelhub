#!/bin/bash
set -e

# "|| true": lần deploy đầu tiên service chưa từng chạy, stop sẽ báo lỗi — bỏ qua.
systemctl stop travelhub-backend || true
