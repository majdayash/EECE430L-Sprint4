# backend_majdayash

A RESTful Flask backend for a USD/LBP currency exchange platform. Supports user authentication, real-time exchange rate tracking, a P2P marketplace, price alerts, wallet management, analytics, audit logging, and admin reporting.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Package Structure](#package-structure)
3. [Prerequisites](#prerequisites)
4. [Environment Setup](#environment-setup)
5. [Database Configuration](#database-configuration)
6. [Running the Server](#running-the-server)
7. [API Reference](#api-reference)
8. [Error Response Schema](#error-response-schema)

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────┐
│                    Flask Application                │
│                                                     │
│  ┌─────────┐  ┌──────────┐  ┌────────────────────┐ │
│  │  Routes │  │ JWT Auth │  │  Rate Limiter      │ │
│  │ (app.py)│  │Middleware│  │  (Flask-Limiter)   │ │
│  └────┬────┘  └──────────┘  └────────────────────┘ │
│       │                                             │
│  ┌────▼──────────────────────────────────────────┐  │
│  │            SQLAlchemy ORM Layer               │  │
│  │   (models: User, Transaction, Offer, …)       │  │
│  └────┬──────────────────────────────────────────┘  │
│       │                                             │
└───────┼─────────────────────────────────────────────┘
        │
   ┌────▼────┐
   │  MySQL  │
   └─────────┘
```

**Key design decisions:**

- Authentication uses **JWT Bearer tokens** (PyJWT). No session cookies.
- Every protected endpoint uses a `require_auth` decorator that decodes and validates the token.
- Admin-only endpoints additionally use a `require_role("ADMIN")` decorator.
- All error responses follow a **uniform JSON schema** — `{"error", "message", "status"}`.
- Rate limiting is applied globally at 60 requests/minute via Flask-Limiter (memory storage).
- CORS is pre-configured for common local frontend dev ports: 3000, 5173, 5500, 8080, 4200.
- Tables are created automatically on first startup via `db.create_all()` — no migrations needed.

---

## Package Structure

```
backend_majdayash/
│
├── app.py              # Flask application, all 45 route definitions,
│                       # JWT/RBAC decorators, global error handlers
├── db_config.py        # MySQL connection string (edit before running)
├── requirements.txt    # All Python dependencies
├── __init__.py
│
└── model/              # SQLAlchemy ORM models (one file per table)
    ├── user.py             # User — id, user_name, password_hashed, role, status
    ├── transaction.py      # Currency exchange record — amounts, direction, timestamp
    ├── offer.py            # P2P marketplace offer — from/to currency, amount, rate, status
    ├── trade.py            # Completed P2P trade — links offer + accepting user
    ├── alert.py            # Price threshold alert — direction, threshold, condition
    ├── notification.py     # In-app notification — type, message, read flag
    ├── watchlist_item.py   # Watchlist entry — user + currency pair
    ├── user_preference.py  # Per-user analytics/history defaults
    ├── wallet.py           # User USD/LBP balances
    ├── audit_log.py        # Immutable security audit trail
    ├── rate_source.py      # Source metadata attached to each submitted rate
    └── rate_anomaly.py     # Flagged outlier rate records
```

---

## Prerequisites

- **Python 3.9+**
- **MySQL 8.0+** running locally on port 3306

Verify:

```bash
python --version
mysql --version
```

---

## Environment Setup

### 1. Create and activate a virtual environment

From the repository root:

```bash
python -m venv venv
```

Activate:

- **Windows (PowerShell):** `.\venv\Scripts\Activate.ps1`
- **Windows (CMD):** `venv\Scripts\activate.bat`
- **macOS / Linux:** `source venv/bin/activate`

### 2. Install dependencies

```bash
pip install -r backend_majdayash/requirements.txt
```

### 3. Create a `.env` file

Create `.env` in the repository root (alongside the `backend_majdayash/` folder):

```env
SECRET_KEY=your-secret-key-here
JWT_SECRET_KEY=your-jwt-secret-here
```

Both values can be any long random string. If omitted the app falls back to `"dev-secret"`.

---

## Database Configuration

### 1. Create the MySQL database

```sql
CREATE DATABASE exchange CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Set the connection string

Open `backend_majdayash/db_config.py` and update it with your MySQL credentials:

```python
DB_CONFIG = "mysql+pymysql://<user>:<password>@127.0.0.1:3306/exchange"
```

Replace `<user>` and `<password>` with your MySQL username and password.

### 3. Tables are auto-created

`db.create_all()` runs on startup and creates every table defined under `model/`. No migration scripts are required.

---

## Running the Server

From the repository root with the virtual environment active:

```bash
python -m flask --app backend_majdayash.app run
```

The server starts at **`http://127.0.0.1:5000`**.

Optional flags:

```bash
# Different port
python -m flask --app backend_majdayash.app run --port 8000

# Debug mode with hot-reload
python -m flask --app backend_majdayash.app run --debug
```

### Verify it is running

```bash
curl http://127.0.0.1:5000/exchangeRate
```

Expected response (when no transactions exist yet):

```json
{"usd_to_lbp": null, "lbp_to_usd": null}
```

---

## API Reference

All request and response bodies are JSON. Authenticated endpoints require:

```
Authorization: Bearer <token>
```

Obtain a token via `POST /authentication`.

---

### Authentication

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/user` | No | Register a new user |
| `POST` | `/authentication` | No | Log in, returns JWT token |

**Register:**
```json
{ "user_name": "alice", "password": "secret123" }
```

**Login response:**
```json
{ "token": "<jwt>" }
```

---

### Transactions

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/transaction` | Yes | Submit a currency exchange |
| `GET` | `/transaction` | No | Get recent public transactions |
| `GET` | `/transactions/export` | Yes | Download own transactions as CSV |

**Submit transaction body:**
```json
{
  "usd_amount": 100,
  "lbp_amount": 150000,
  "transaction_type": "usd-to-lbp"
}
```
`transaction_type` is either `"usd-to-lbp"` or `"lbp-to-usd"`.

---

### Exchange Rate

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/exchangeRate` | No | Current average buy/sell rates |

---

### Rate History & Analytics

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/history/rate` | Optional | Historical rate data points |
| `GET` | `/analytics/rate` | Optional | Aggregated rate statistics |

**Query parameters (all optional when user has preferences saved):**

| Parameter | Example | Description |
|-----------|---------|-------------|
| `direction` | `USD_LBP` or `LBP_USD` | Which direction to query |
| `from_date` | `2026-01-01T00:00:00` | Start of time range (ISO 8601) |
| `to_date` | `2026-02-01T00:00:00` | End of time range |
| `from_range_hours` | `72` | Shorthand: last N hours (overrides from_date) |
| `interval` | `hour`, `day`, `week` | Grouping interval for analytics |

---

### P2P Marketplace

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/market/offers` | Yes | Post a new exchange offer |
| `GET` | `/market/offers` | No | Browse open offers |
| `POST` | `/market/offers/<id>/accept` | Yes | Accept an offer (completes trade) |
| `POST` | `/market/offers/<id>/cancel` | Yes | Cancel your own offer |
| `GET` | `/market/me/offers` | Yes | Your posted offers |
| `GET` | `/market/me/trades` | Yes | Your completed trades |

**Post offer body:**
```json
{
  "from_currency": "USD",
  "to_currency": "LBP",
  "amount_from": 100,
  "rate": 89500
}
```

---

### Alerts

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/alerts` | Yes | Create a price threshold alert |
| `GET` | `/alerts` | Yes | List your alerts |
| `DELETE` | `/alerts/<id>` | Yes | Delete an alert |

**Create alert body:**
```json
{
  "direction": "USD_LBP",
  "threshold": 90000,
  "condition": "ABOVE"
}
```
`condition` is `"ABOVE"` or `"BELOW"`.

---

### Notifications

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/notifications` | Yes | List your notifications |
| `PATCH` | `/notifications/<id>/read` | Yes | Mark a notification as read |
| `DELETE` | `/notifications/<id>` | Yes | Delete a notification |

---

### Watchlist

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `POST` | `/watchlist` | Yes | Add a currency pair to watchlist |
| `GET` | `/watchlist` | Yes | List your watchlist |
| `DELETE` | `/watchlist/<id>` | Yes | Remove a watchlist item |

---

### Preferences

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/preferences` | Yes | Get your saved analytics/history defaults |
| `PUT` | `/preferences` | Yes | Update your defaults |

**Update preferences body:**
```json
{
  "default_from_range_hours": 72,
  "default_interval": "day",
  "default_direction": "USD_LBP"
}
```

---

### Wallet

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/wallet` | Yes | Get your own wallet balance |
| `PUT` | `/wallet` | Yes | Deposit / set wallet balance |
| `GET` | `/wallet/user/<id>` | Yes | Get wallet by user ID (admin or self) |

**Deposit body:**
```json
{ "usd_balance": 500, "lbp_balance": 1000000 }
```

---

### Audit Logs

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/me/audit` | Yes | Your own audit log |
| `GET` | `/admin/audit` | Admin | All users' audit logs |

**Query parameters:** `limit`, `offset`, `event_type` (admin only also accepts `user_id`).

---

### Admin Endpoints

All require `role = ADMIN`.

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/admin/users` | List all users |
| `PATCH` | `/admin/users/<id>/status` | Activate / deactivate a user |
| `GET` | `/admin/stats/transactions` | Platform-wide transaction stats |
| `GET` | `/admin/rate/quality` | Rate anomalies and source summary |
| `GET/PUT` | `/admin/users/<id>/preferences` | Manage any user's preferences |
| `GET/POST/DELETE` | `/admin/users/<id>/alerts` | Manage any user's alerts |
| `GET` | `/admin/reports/volume` | Volume report (by time bucket) |
| `GET` | `/admin/reports/activity` | User activity report |
| `GET` | `/admin/reports/market` | Marketplace report |
| `POST` | `/admin/backup` | Trigger data backup |
| `GET` | `/admin/backup/status` | Get latest backup status |
| `POST` | `/admin/restore` | Restore from backup |

---

## Error Response Schema

All errors return a consistent JSON body:

```json
{
  "error": "Bad Request",
  "message": "usd_amount must be a positive number",
  "status": 400
}
```

| Code | Phrase | Typical cause |
|------|--------|---------------|
| `400` | Bad Request | Missing or invalid request fields |
| `401` | Unauthorized | Missing or expired JWT token |
| `403` | Forbidden | Valid token but insufficient permissions |
| `404` | Not Found | Resource does not exist |
| `409` | Conflict | Duplicate resource (e.g. username already taken) |
| `429` | Too Many Requests | Rate limit exceeded (60 req/min) |
| `500` | Internal Server Error | Unexpected server-side failure |
