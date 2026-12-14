# Secure DMS (starter release)

A Docker Compose starter for an organization-oriented document management system.
It is designed to be created on Windows, pushed to Git, then cloned and run on Linux.

## Included in this release

- Nginx reverse proxy (only public entry point)
- Java Spring Boot API: user registration, login, TOTP 2FA enrollment/verification,
  document upload/list/download, SHA-256, basic audit events
- Python FastAPI document engine: health endpoint and detached SHA-256 manifest signing
  using an uploaded PKCS#12 certificate
- PostgreSQL database
- Local Docker volumes for database and document data
- Basic browser UI

## Important security boundary

This is a runnable development/MVP baseline, **not a production-certified DMS**.
Before production: add organization/department administration, per-document ACLs,
malware scanning, immutable/off-host audit shipping, key custody/HSM, certificate
revocation and trusted timestamp validation, backup/restore drills, rate limiting
at the identity layer, CSRF protection if switching to cookies, and independent
security testing. Do not expose the Java or Python ports publicly.

The image signature workflow produces a detached cryptographic manifest for the
original image; it does not embed a cryptographic signature into JPEG/PNG pixels.
The PDF signing integration is intentionally not represented as completed in this
starter. A visible signature stamp is not equivalent to a PDF digital signature.

## Requirements

- Docker Desktop on Windows (WSL2 backend) or Docker Engine + Compose plugin on Linux
- Git
- Ports 80 and 443 available (HTTPS requires your own certificate)

## Run locally

1. Copy `.env.example` to `.env` and change every secret.
2. For local HTTP testing, leave `NGINX_HTTPS=off`.
3. Run:

   ```bash
   docker compose up --build -d
   docker compose ps
   ```

4. Open http://localhost
5. Register the first user through the UI. The first account is not automatically
   an administrator in this starter; assign administrative roles through the database
   only in a controlled development environment until the admin workflow is added.

## Windows -> Git -> Linux

Create the project directory, extract/copy the files, then:

```powershell
git init
git add .
git commit -m "Initial Secure DMS"
git branch -M main
git remote add origin https://github.com/YOUR-ORG/secure-dms.git
git push -u origin main
```

On Linux:

```bash
git clone https://github.com/YOUR-ORG/secure-dms.git
cd secure-dms
cp .env.example .env
nano .env
docker compose up --build -d
docker compose ps
docker compose logs -f
```

Do not commit `.env`, certificates, private keys, uploaded documents, or database
volumes. `.gitignore` excludes these paths.

## HTTPS

Put a certificate and private key in `nginx/certs/fullchain.pem` and
`nginx/certs/privkey.pem`, then use the HTTPS server block in `nginx/conf.d/default.conf`
(or follow its comments). Terminate TLS at Nginx. For a public deployment, use a
trusted CA certificate and redirect HTTP to HTTPS.

## API overview

- `POST /api/auth/register` `{ "username":"alice", "password":"...", "email":"..." }`
- `POST /api/auth/login` `{ "username":"alice", "password":"..." }`
- `POST /api/auth/2fa/verify` `{ "challengeToken":"...", "code":"123456" }`
- `POST /api/auth/2fa/setup` Authorization: `Bearer <token>`
- `POST /api/auth/2fa/enable` `{ "code":"123456" }` Authorization: Bearer token
- `POST /api/documents` multipart `file` Authorization: Bearer token
- `GET /api/documents` Authorization: Bearer token
- `GET /api/documents/{id}/download` Authorization: Bearer token
- `POST /engine/image-manifest` multipart `file` + `p12` + `p12_password`
  (internal service; call from trusted network only)

The API uses JWT bearer tokens. TOTP enrollment returns a secret and otpauth URI;
display the URI as a QR code in a future UI iteration and verify it before enabling.
