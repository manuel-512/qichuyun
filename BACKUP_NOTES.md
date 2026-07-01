# Qichuyun App Backup

This branch is a sanitized source snapshot created on 2026-07-01.

Excluded from upload:
- local Git metadata
- node_modules / unpackage / IDE folders
- .env files, keystores, signing files, logs, archives, built app packages

Sanitized before upload:
- map/vendor app keys in config.js and manifest.json
- signing passwords in manifest.json
