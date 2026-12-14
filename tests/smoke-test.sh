#!/usr/bin/env sh
set -eu
curl -fsS http://localhost/health
printf '\nRegister test account (change username each run):\n'
curl -sS -X POST http://localhost/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"testuser01","password":"ChangeThisPassword123!","email":"test@example.invalid","organization":"Lab"}'
printf '\n'
