#!/bin/bash
set -e

# Retry vì app cần vài giây để Flyway migrate + JPA khởi động xong trước khi
# /actuator/health trả UP — CodeDeploy tự rollback nếu script này exit khác 0.
for i in $(seq 1 15); do
    if curl -sf http://localhost:8080/actuator/health | grep -q '"status":"UP"'; then
        echo "Service is up"
        exit 0
    fi
    sleep 4
done

echo "Service did not become healthy in time"
exit 1
