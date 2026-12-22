# mitsubishi-hvac-controller (Spring Boot 4.2 / Java 25)

Hardened Spring Boot 4.2.1 / Java 25 (LTS) port of [`mitsubishi-hvac-controller`](https://github.com/KimMoritz/mitsubishi-hvac-controller), using Thymeleaf, Spring Security 7, SQLite (WAL mode), and the Java [`hvac-ir-control`](https://github.com/KimMoritz/hvac-ir-control-java) library.

## Security Hardening vs. Original Python App

- **No hardcoded secrets or default passwords**: on first start without `APP_ADMIN_PASSWORD`, a cryptographically random 20-character bootstrap password is generated and logged once; the user is forced to rotate it on first login.
- **Adaptive password hashing**: BCrypt with cost factor 12.
- **Strong password policy**: minimum 12 characters; password changes require verifying the current password.
- **CSRF protection**: enabled on every state-changing endpoint (`POST /settings`, `POST /power`, `POST /logout`, `POST /register`, `POST /reset-password`). `GET /power` is rejected (`405`).
- **Role-based authorization**: `/register` requires `ROLE_ADMIN`; `/settings`, `/power`, `/reset-password` require authentication (fixes the original unauthenticated `/reset_password`).
- **Brute-force protection**: per-IP sliding-window rate limit on `POST /login` plus per-account failure tracking and temporary lockout stored in SQLite.
- **Session hardening**: `HttpOnly`, `SameSite=Strict`, `Secure` cookie (`HVAC_SESSION`), session fixation protection (`changeSessionId`), 20-minute idle timeout, max 2 concurrent sessions.
- **Strict security headers**: self-contained CSS with `script-src 'none'; style-src 'self'` CSP, HSTS, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`.
- **Safe defaults**: binds to `127.0.0.1` by default for deployment behind a TLS reverse proxy (Caddy/nginx); hides stack traces and internal error details.
- **Audit logging**: logs security and HVAC control events (`SET_HVAC`, `POWER_ON`, `POWER_OFF`, `REGISTER_USER`, `PASSWORD_CHANGED`, lockouts).
- **Bug fixes**: fixed copy-paste dropdown labels on `/settings`, fixed missing `default` fallback on `POWER_ON`, fixed `vanne_vertical_mode` logging, and serialized GPIO transmissions.

## Prerequisites

- **Java 25 (LTS)**
- **Maven 3.9+**
- **`hvac-ir-control:1.2.0`** installed in your local Maven repo (from the companion `hvac-ir-control-java` repo via `mvn clean install`).

## Build & Test

```bash
mvn clean test
mvn clean package
```

## Configuration (Environment Variables)

| Variable | Default | Description |
| --- | --- | --- |
| `DB_PATH` | `./data/hvac-controller.db` | Path to local SQLite database file |
| `SERVER_ADDRESS` | `127.0.0.1` | Bind address (keep loopback behind TLS proxy) |
| `SERVER_PORT` | `8080` | HTTP port |
| `SESSION_COOKIE_SECURE` | `true` | Set `false` only for local plain-HTTP testing |
| `HVAC_HSTS_ENABLED` | `true` | Enable HSTS header |
| `HVAC_IR_MODE` | `mock` | `pigpio` on Raspberry Pi, `mock` elsewhere |
| `HVAC_GPIO_PIN` | `22` | BCM GPIO pin connected to the IR LED |
| `APP_ADMIN_USERNAME` | `admin` | Bootstrap admin username (first start only) |
| `APP_ADMIN_EMAIL` | `admin@localhost` | Bootstrap admin email (first start only) |
| `APP_ADMIN_PASSWORD` | *(random)* | Bootstrap admin password (first start only) |
| `HVAC_MAX_FAILED_ATTEMPTS` | `5` | Failed logins before temporary lockout |
| `HVAC_LOCKOUT_MINUTES` | `15` | Lockout duration |
| `HVAC_IP_RATE_LIMIT` | `20` | Max `POST /login` requests per IP per minute |

## Running Locally (Dev / Mock IR)

```bash
SESSION_COOKIE_SECURE=false HVAC_HSTS_ENABLED=false HVAC_IR_MODE=mock \
  java -jar target/mitsubishi-hvac-controller-2.0.0.jar
```

## Hardware, Wiring & Raspberry Pi Setup

For a beginner-friendly **parts list**, **step-by-step wiring diagram**, **transistor pinout guide**, and complete **Raspberry Pi configuration** (Java 25, `pigpio`, `systemd` service, Caddy HTTPS, and troubleshooting), see **[docs/HARDWARE_AND_SETUP.md](docs/HARDWARE_AND_SETUP.md)**.

> **Note:** `pigpio` supports Raspberry Pi Zero W, Zero 2 W, 1, 2, 3, and 4 — it does **not** support Raspberry Pi 5.

## Deploying on Raspberry Pi (Internet-Facing)

See [docs/HARDWARE_AND_SETUP.md](docs/HARDWARE_AND_SETUP.md) for the full walkthrough. In short:

1. Install **Java 25** and `libpigpio.so` (and disable `pigpiod` so it doesn't conflict with direct FFM access).
2. Run behind a TLS reverse proxy such as **Caddy** (automatic Let's Encrypt HTTPS):
   ```caddy
   hvac.example.com {
       reverse_proxy 127.0.0.1:8080
   }
   ```
3. Run with `--enable-native-access=ALL-UNNAMED` and `HVAC_IR_MODE=pigpio` via `systemd`, keeping secrets in `/etc/hvac-controller.env` (`chmod 600`).
4. Expose only port `443` (and `80` for ACME redirect) to the internet — never expose port `8080` directly.
