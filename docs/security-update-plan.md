# Security Update Plan for Cloud Deployment

**Date**: 2025-11-25  
**Target Environment**: Production  
**Deployment URL**: http://59.110.221.78  

---

## Executive Summary

This document outlines the security hardening steps required before deploying the Biodiversity System to the cloud server. The plan addresses critical security vulnerabilities found during the pre-deployment security review.

---

## Phase 1: Immediate Security Fixes (Before Deployment)

### 1.1 Create Production Configuration File

**Task**: Create `application-prod.yaml` with environment variable placeholders

**Environment Variables Required**:

| Variable | Description | Example |
|----------|-------------|---------|
| `DB_HOST` | MySQL database host | `127.0.0.1` |
| `DB_PORT` | MySQL database port | `3306` |
| `DB_NAME` | Database name | `ruoyi-vue-pro` |
| `DB_USERNAME` | Database username | `root` |
| `DB_PASSWORD` | Database password | `your_secure_password` |
| `REDIS_HOST` | Redis host | `127.0.0.1` |
| `REDIS_PORT` | Redis port | `6379` |
| `REDIS_PASSWORD` | Redis password | (set strong password) |
| `GEOSERVER_URL` | GeoServer base URL | `http://10.10.192.18:8080/geoserver` |
| `GEOSERVER_USERNAME` | GeoServer username | `admin` |
| `GEOSERVER_PASSWORD` | GeoServer password | (set strong password) |

**AI Service API Keys** (Optional - configure only if using):

| Variable | Service |
|----------|---------|
| `AI_OPENAI_API_KEY` | OpenAI |
| `AI_DEEPSEEK_API_KEY` | DeepSeek |
| `AI_QIANFAN_API_KEY` | Baidu Qianfan |
| `AI_QIANFAN_SECRET_KEY` | Baidu Qianfan Secret |
| `AI_ZHIPUAI_API_KEY` | ZhipuAI |
| `AI_DOUBAO_API_KEY` | Doubao |

**Status**: ✅ Completed (2025-11-25)

---

### 1.2 Remove/Mask Hardcoded Credentials

**Files to Update**:

1. `application.yaml` - Remove all hardcoded API keys
2. `application-local.yaml` - Keep for local development only
3. `application-dev.yaml` - Update with placeholders
4. `application-module-webgis.yaml` - Use environment variables

**Action Items**:
- [x] Replace all API keys with `${ENV_VAR:default}` syntax
- [x] Add comments indicating environment variables needed
- [x] Ensure local development still works with defaults

**Status**: ✅ Completed (2025-11-25)

---

### 1.3 Database User Cleanup

**SQL Script**: `sql/security/01_production_user_cleanup.sql`

**Users to Remove**:
- `yudao` (id=100)
- `yuanma` (id=103)
- `test` (id=104)
- `admin107` (id=107)
- `admin108` (id=108)
- `admin109` (id=109)
- `admin110` (id=110)
- `test` (id=111)
- `newobject` (id=112)
- `aoteman` (id=113)
- `hrmgr` (id=114)
- `aotemane` (id=115)
- `admin123` (id=117)
- `goudan` (id=118)
- `hh` (id=131)
- `wwbwwb` (id=139)

**Admin Password Update**:
- Update `admin` (id=1) password to BCrypt hash of `Nefu1952@`
- BCrypt Hash: `$2a$10$AkFV8l27qzuXmpt0gZUE4OTAWzgyO3RL9zyvZcZj0sHm3X5bh.Fxa`

**Status**: ✅ SQL Script Created (2025-11-25) - Execute on production database

---

### 1.4 Security Configuration Hardening

**Changes Required**:

| Setting | Current | Production |
|---------|---------|------------|
| `captcha.enable` | `false` | `true` |
| `actuator.exposure.include` | `*` | `health,info` |
| `druid.stat-view-servlet.login-username` | (empty) | Set credentials |
| `druid.stat-view-servlet.login-password` | (empty) | Set credentials |
| `sms-code.begin-code` | `9999` | `0000` |
| `sms-code.end-code` | `9999` | `9999` |
| `security.mock-enable` | `true` | `false` |
| `demo` | varies | `false` |

**Status**: ✅ Completed in application-prod.yaml (2025-11-25)

---

## Phase 2: Frontend Configuration

### 2.1 Update Production Environment

**File**: `yudao-ui/yudao-ui-admin-vue3/.env.prod`

**Changes**:
```env
VITE_BASE_URL='http://59.110.221.78'
VITE_APP_CAPTCHA_ENABLE=true
VITE_MALL_H5_DOMAIN='http://59.110.221.78'
VITE_GOVIEW_URL='http://59.110.221.78:3000'
```

**Status**: ✅ Completed (2025-11-25)

---

## Phase 3: Documentation & Verification

### 3.1 Update README.md

Add production deployment section with:
- Environment variable setup instructions
- Security checklist
- Database initialization steps

**Status**: ✅ Completed (2025-11-25)

### 3.2 Pre-Deployment Checklist

Before deploying, verify:

- [ ] All environment variables are set on the server
- [ ] Database password is changed from default
- [ ] Redis password is configured
- [ ] SSL/HTTPS is configured (recommended)
- [ ] Firewall rules are in place
- [ ] Test users are removed from database
- [ ] Admin password is rotated
- [ ] Captcha is enabled
- [ ] Actuator endpoints are restricted
- [ ] Druid console is protected
- [ ] API keys are set via environment variables (if using AI features)

---

## Environment Variable Setup Guide

### Linux/macOS

Add to `/etc/environment` or `~/.bashrc`:

```bash
export DB_HOST=127.0.0.1
export DB_PORT=3306
export DB_NAME=ruoyi-vue-pro
export DB_USERNAME=root
export DB_PASSWORD=your_secure_password
export REDIS_HOST=127.0.0.1
export REDIS_PORT=6379
export REDIS_PASSWORD=your_redis_password
export GEOSERVER_URL=http://10.10.192.18:8080/geoserver
export GEOSERVER_USERNAME=admin
export GEOSERVER_PASSWORD=your_geoserver_password
```

### Systemd Service

Create `/etc/systemd/system/biodiversity.service`:

```ini
[Unit]
Description=Biodiversity System Backend
After=network.target mysql.service redis.service

[Service]
Type=simple
User=appuser
WorkingDirectory=/opt/biodiversity
Environment="DB_HOST=127.0.0.1"
Environment="DB_PORT=3306"
Environment="DB_NAME=ruoyi-vue-pro"
Environment="DB_USERNAME=root"
Environment="DB_PASSWORD=your_secure_password"
Environment="REDIS_HOST=127.0.0.1"
Environment="REDIS_PORT=6379"
Environment="REDIS_PASSWORD=your_redis_password"
ExecStart=/usr/bin/java -jar yudao-server.jar --spring.profiles.active=prod
Restart=always

[Install]
WantedBy=multi-user.target
```

---

## Rollback Plan

If issues occur after deployment:

1. Stop the application service
2. Restore database from backup
3. Revert to previous JAR file
4. Restart with previous configuration

---

## Phase 4: Server-Side Tasks on Host 59.110.221.78

### 4.1 One-Time Server Provisioning (59.110.221.78)

Run these steps once when preparing the production server:

- [ ] **Create application user & directories**
  - Create a non-root user (e.g. `appuser`) to run the backend service.
  - Create `/opt/biodiversity` and copy the built `yudao-server.jar` and frontend artifacts.
- [ ] **Install and secure MySQL**
  - Install MySQL server (5.7+ or compatible).
  - Set a strong password for MySQL `root` (do not use the defaults from docs).
  - Create database `ruoyi-vue-pro` and import the schema/data according to `sql/` docs.
- [ ] **Install and secure Redis**
  - Install Redis and configure a non-empty `requirepass`.
  - Bind Redis to localhost or restrict access via firewall.
- [ ] **(Optional) Install GeoServer**
  - If using WebGIS, ensure GeoServer is reachable from backend at the URL configured in `GEOSERVER_URL`.

### 4.2 Configure Environment & Systemd on 59.110.221.78

Configure environment variables and systemd as follows:

- [ ] **Environment variables** (e.g. `/etc/environment` or systemd `Environment=`):
  - `DB_HOST=127.0.0.1`
  - `DB_PORT=3306`
  - `DB_NAME=ruoyi-vue-pro`
  - `DB_USERNAME=root` (or a dedicated DB user)
  - `DB_PASSWORD=your_secure_password`
  - `REDIS_HOST=127.0.0.1`
  - `REDIS_PORT=6379`
  - `REDIS_PASSWORD=your_redis_password`
  - `GEOSERVER_URL=http://10.10.192.18:8080/geoserver` (or production GeoServer URL)
  - `GEOSERVER_USERNAME=admin`
  - `GEOSERVER_PASSWORD=your_geoserver_password`
  - `DRUID_PASSWORD=your_druid_console_password`

- [ ] **Systemd service** `/etc/systemd/system/biodiversity.service`:
  - Use the example service definition in this document.
  - Ensure `User=appuser`, `WorkingDirectory=/opt/biodiversity`, and `ExecStart=/usr/bin/java -jar yudao-server.jar --spring.profiles.active=prod`.
  - Run `systemctl daemon-reload` and `systemctl enable biodiversity`.

- [ ] **Run production security SQL cleanup** (once):
  - `mysql -u root -p ruoyi-vue-pro < sql/security/01_production_user_cleanup.sql`

### 4.3 Network, HTTPS & Firewall (59.110.221.78)

- [ ] **Nginx reverse proxy**
  - Serve the built admin frontend at `http://59.110.221.78`.
  - Proxy `/admin-api` and `/app-api` to `http://127.0.0.1:48080`.
- [ ] **HTTPS (recommended)**
  - Configure TLS certificate (e.g. Let’s Encrypt) for `59.110.221.78` or its domain.
- [ ] **Firewall**
  - Expose only required ports (e.g. 80/443, possibly 22 for SSH).
  - Restrict MySQL, Redis, and Druid ports to localhost or trusted IPs.

### 4.4 Operational Checklist Before Go-Live (59.110.221.78)

On the production host, verify the following before announcing go-live:

- [ ] **Backend health**
  - `curl http://127.0.0.1:48080/actuator/health` returns `{"status":"UP"}`.
- [ ] **Login & security**
  - Admin user can log in using the configured production password.
  - Captcha is enabled on the login page.
  - Test/demo users cannot log in (SQL cleanup applied).
- [ ] **Druid & Actuator**
  - Druid console is only accessible from localhost and requires the `DRUID_PASSWORD`.
  - Only `/actuator/health` and `/actuator/info` are exposed.
- [ ] **Frontend & API routing**
  - Visiting `http://59.110.221.78` loads the admin UI.
  - Admin UI calls to `/admin-api` succeed and hit the production backend.
  - Website frontend (if deployed) can reach `/app-api` with correct tenant headers.
- [ ] **Data & multi-tenancy**
  - Tenant `1` data is visible and correct in both admin and website frontends.
  - No test/demo tenant data is publicly exposed.
- [ ] **Monitoring & logs**
  - Application logs are written under `${user.home}/logs/` as configured.
  - Disk usage and CPU/memory are within acceptable limits under expected load.

---

## Security Contacts

For security-related issues, contact the development team immediately.

---

## Revision History

| Date | Version | Author | Changes |
|------|---------|--------|---------|
| 2025-11-25 | 1.0 | AI Assistant | Initial security plan |
