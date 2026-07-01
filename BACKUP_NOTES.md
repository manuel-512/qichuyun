# Qichuyun Web Backup

This branch is a sanitized source snapshot created on 2026-07-01.

Excluded from upload:
- local Git metadata
- node_modules / target / logs / IDE folders
- .env files, jwt.txt, SSL/certificate files, archives, upload files, docker image exports

Sanitized before upload:
- hardcoded fallback secrets in docker-compose.yml were replaced with placeholders
