# Dalyda Stock Manager — API Testing Guide

**Base URL:** `http://localhost:8087`  
**Swagger UI:** `http://localhost:8087/swagger-ui/index.html`  
**Total Endpoints:** 70

---

## Table of Contents

1. [Getting Started](#getting-started)
2. [Role Permissions Overview](#role-permissions-overview)
3. [Authentication](#1-authentication)
4. [User Management](#2-user-management)
5. [Stock](#3-stock)
6. [Sales](#4-sales)
7. [Debt](#5-debt)
8. [Advance](#6-advance)
9. [Till](#7-till)
10. [Demo Data Reference](#demo-data-reference)
11. [Error Reference](#error-reference)
12. [End-to-End Test Flow](#end-to-end-test-flow)

---

## Getting Started

### Start the Application

**Local (Maven):**
```powershell
mvn spring-boot:run
```

**Docker (app + PostgreSQL):**
```powershell
docker-compose up --build
```
| Service | URL |
|---|---|
| API | `http://localhost:8087` |
| Swagger UI | `http://localhost:8087/swagger-ui/index.html` |
| Emails (MailHog) | `http://localhost:8025` |

---

### Authentication Header

Every protected endpoint requires:
```
Authorization: Bearer <token>
Content-Type: application/json
```

---

### Demo Accounts

| Email | Password | Role |
|---|---|---|
| `superadmin@dalyda.com` | `password` | SUPER_ADMIN |
| `admin@dalyda.com` | `password` | ADMIN |
| `user@dalyda.com` | `password` | USER |

---

## Role Permissions Overview

| Role | Can Do |
|---|---|
| **USER** | View stock, create sales, view sales, add debts/advances, view till |
| **ADMIN** | Everything USER can + update/delete debts/advances, view financial amounts, export Excel |
| **SUPER_ADMIN** | Everything ADMIN can + add/update/delete stock, update/delete sales, all audit trails, user management |

---

## 1. Authentication

**Base path:** `/api/v1/auth`

---

### POST /login — Get JWT Token
> **Public** — no token required.
```http
POST http://localhost:8087/api/v1/auth/login
Content-Type: application/json

{
  "email": "superadmin@dalyda.com",
  "password": "password"
}
```
**Response:**
```json
{
  "message": "token to be used to login",
  "data": "eyJhbGciOiJIUzI1NiJ9..."
}
```
> Copy the `data` value and use it as `Authorization: Bearer <token>` in all subsequent requests.

---

### POST /logout — Revoke Token
> **Authenticated** — any valid token.
```http
POST http://localhost:8087/api/v1/auth/logout
Authorization: Bearer <token>
```

---

## 2. User Management

**Base path:** `/api/v1/user`  
> **SUPER_ADMIN** required for: registration, update user, password reset, delete, audit trail.  
> **ADMIN or SUPER_ADMIN** required for: view users, search, counts.

---

### POST /registration — Register New User *(Super Admin)*
> A temporary password is auto-generated and emailed to the new user.
```http
POST http://localhost:8087/api/v1/user/registration?role=USER
Authorization: Bearer <token>
Content-Type: application/json

{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@dalyda.com",
  "phoneNumber": "+250781234567"
}
```
> `role` options: `USER`, `ADMIN`, `SUPER_ADMIN`

---

### POST /password/change — Change Own Password
> **Authenticated** — any role. User changes their own password.
```http
POST http://localhost:8087/api/v1/user/password/change
Authorization: Bearer <token>
Content-Type: application/json

{
  "currentPassword": "a3f9b2c1d4",
  "newPassword": "MyNewPassword123",
  "confirmPassword": "MyNewPassword123"
}
```

---

### POST /password/reset — Super Admin Resets a User's Password *(Super Admin)*
> Generates a new temporary password and emails it to the user.
```http
POST http://localhost:8087/api/v1/user/password/reset?email=jane.doe@dalyda.com
Authorization: Bearer <token>
```

---

### POST /password/forgot — Forgot Password *(Public)*
> No token required. A temporary password is sent to the email address if it exists.
```http
POST http://localhost:8087/api/v1/user/password/forgot
Content-Type: application/json

{
  "email": "user@dalyda.com"
}
```

---

### GET /count/total — Total Users Count
```http
GET http://localhost:8087/api/v1/user/count/total
Authorization: Bearer <token>
```

---

### GET /count/admins — Total Admins Count
```http
GET http://localhost:8087/api/v1/user/count/admins
Authorization: Bearer <token>
```

---

### GET /count/super-admins — Total Super Admins Count *(Super Admin)*
```http
GET http://localhost:8087/api/v1/user/count/super-admins
Authorization: Bearer <token>
```

---

### GET / — All Users (Paginated)
```http
GET http://localhost:8087/api/v1/user?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /search — Search Users
```http
GET http://localhost:8087/api/v1/user/search?keyword=jane&page=0&size=10
Authorization: Bearer <token>
```

---

### PUT /update/{id} — Update User *(Super Admin)*
> All fields optional — only send fields that need to change.
```http
PUT http://localhost:8087/api/v1/user/update/00000000-0000-0000-0000-000000000002
Authorization: Bearer <token>
Content-Type: application/json

{
  "firstName": "John",
  "lastName": "Updated",
  "phoneNumber": "+250780000001"
}
```

---

### DELETE /delete/{id} — Delete User *(Super Admin)*
```http
DELETE http://localhost:8087/api/v1/user/delete/00000000-0000-0000-0000-000000000002
Authorization: Bearer <token>
```

---

### GET /{id}/audit-trail — User Audit Trail *(Super Admin)*
> Returns the full history of actions performed on a user account.
```http
GET http://localhost:8087/api/v1/user/00000000-0000-0000-0000-000000000002/audit-trail?page=0&size=10
Authorization: Bearer <token>
```

---

## 3. Stock

**Base path:** `/api/v1/stock`  
> All authenticated roles can read stock.  
> **SUPER_ADMIN** required for: add, update, delete, audit trail.

---

### POST /add — Add Single Stock Item
```http
POST http://localhost:8087/api/v1/stock/add
Authorization: Bearer <token>
Content-Type: application/json

{
  "code": "STK-010",
  "name": "Cotton Bale Premium",
  "containerName": "Warehouse A",
  "quantity": 50,
  "weight": "75KG",
  "price": 120.00
}
```
> `weight` is free text — enter any value that matches your inventory (e.g. `75KG`, `45KG`).  
> `code` is assigned by you and is used when creating a sale.

---

### GET /template/download — Download Excel Upload Template
> Downloads a `.xlsx` template. Fill it in and use for bulk upload.
```http
GET http://localhost:8087/api/v1/stock/template/download
Authorization: Bearer <token>
```
> Template columns: **Item Code, Item Name, Container Name, Quantity, Weight, Price**

---

### POST /bulk-upload — Bulk Upload Stock from Excel
> Upload multiple stock items at once using the downloaded template.
```bash
curl -X POST http://localhost:8087/api/v1/stock/bulk-upload \
  -H "Authorization: Bearer <token>" \
  -F "file=@stock_upload.xlsx"
```

---

### GET / — All Stock (Paginated)
```http
GET http://localhost:8087/api/v1/stock/?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /search — Search Stock
> All parameters optional. Results match any combination.
```http
GET http://localhost:8087/api/v1/stock/search?keyword=cotton&containerName=Warehouse A&page=0&size=10
Authorization: Bearer <token>
```

---

### GET /total — Total Stock Count
```http
GET http://localhost:8087/api/v1/stock/total
Authorization: Bearer <token>
```

---

### GET /value — Total Stock Value *(Admin, Super Admin)*
```http
GET http://localhost:8087/api/v1/stock/value
Authorization: Bearer <token>
```

---

### GET /container/names — Distinct Container Names
> Returns a list of all unique container names stored in the system.
```http
GET http://localhost:8087/api/v1/stock/container/names
Authorization: Bearer <token>
```

---

### GET /weights — Distinct Weight Values
> Returns all unique weight values stored in stock (e.g. `45KG`, `75KG`).  
> Use this to populate weight dropdowns in the UI.
```http
GET http://localhost:8087/api/v1/stock/weights
Authorization: Bearer <token>
```

---

### GET /lookup/{code} — Lookup Item Name and Weight by Code
> Used in the Add Sale form: enter an item code to auto-fill item name and weight.  
> If multiple stock items share the same code, a message is returned instead.
```http
GET http://localhost:8087/api/v1/stock/lookup/STK-001
Authorization: Bearer <token>
```
**Response (single match):**
```json
{
  "message": "Lookup result",
  "data": {
    "code": "STK-001",
    "name": "Cotton Bale Grade A",
    "weight": "75KG",
    "message": null
  }
}
```
**Response (multiple matches):**
```json
{
  "message": "Lookup result",
  "data": {
    "code": "STK-001",
    "name": null,
    "weight": null,
    "message": "There is more than one product with the same code"
  }
}
```

---

### PUT /update/{id} — Update Stock *(Super Admin)*
> All fields optional.
```http
PUT http://localhost:8087/api/v1/stock/update/10000000-0000-0000-0000-000000000001
Authorization: Bearer <token>
Content-Type: application/json

{
  "quantity": 200,
  "price": 90.00
}
```

---

### DELETE /delete/{id} — Delete Stock *(Super Admin)*
```http
DELETE http://localhost:8087/api/v1/stock/delete/10000000-0000-0000-0000-000000000001
Authorization: Bearer <token>
```

---

### GET /{id}/audit-trail — Stock Audit Trail *(Super Admin)*
> Returns the full history of add/update/delete actions for a stock item.
```http
GET http://localhost:8087/api/v1/stock/10000000-0000-0000-0000-000000000001/audit-trail
Authorization: Bearer <token>
```

---

## 4. Sales

**Base path:** `/api/v1/sales`  
> All authenticated roles can view sales and create sales.  
> **SUPER_ADMIN** required for: update, delete, audit trail.  
> **ADMIN or SUPER_ADMIN** required for: financial amounts, export.

> **How pricing works:** `price` is entered by the user and must be **at or above** the stock item's minimum price. `totalPrice = price × quantity`. Adding a sale automatically creates a `SALE_INCOME` till entry. Deleting a sale reverses that till entry and restores stock.

---

### POST /add — Add New Sale
> Deducts the sold quantity from stock and records a SALE_INCOME entry in the till.
```http
POST http://localhost:8087/api/v1/sales/add
Authorization: Bearer <token>
Content-Type: application/json

{
  "code": "STK-001",
  "quantity": 2,
  "price": 85.00,
  "date": "2026-06-15"
}
```

---

### GET / — All Sales (Paginated)
```http
GET http://localhost:8087/api/v1/sales?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /search — Search Sales
> All parameters optional. Date format: `YYYY-MM-DD`.
```http
GET http://localhost:8087/api/v1/sales/search?name=cotton&containerName=Warehouse A&startDate=2026-01-01&endDate=2026-12-31&page=0&size=10
Authorization: Bearer <token>
```

---

### GET /today/count — Today's Sales Count
```http
GET http://localhost:8087/api/v1/sales/today/count
Authorization: Bearer <token>
```

---

### GET /today/amount — Today's Sales Amount *(Admin, Super Admin)*
```http
GET http://localhost:8087/api/v1/sales/today/amount
Authorization: Bearer <token>
```

---

### GET /total — Weekly Sales Count
```http
GET http://localhost:8087/api/v1/sales/total
Authorization: Bearer <token>
```

---

### GET /value — Weekly Sales Value *(Admin, Super Admin)*
```http
GET http://localhost:8087/api/v1/sales/value
Authorization: Bearer <token>
```

---

### GET /recent — Top 5 Recent Sales
```http
GET http://localhost:8087/api/v1/sales/recent
Authorization: Bearer <token>
```

---

### GET /code/{code} — All Sales for an Item Code
> Returns a list — multiple sales can exist for the same code.
```http
GET http://localhost:8087/api/v1/sales/code/STK-001
Authorization: Bearer <token>
```

---

### GET /export — Export Sales to Excel *(Admin, Super Admin)*
> Downloads a `.xlsx` file filtered by date range.
```bash
curl -X GET "http://localhost:8087/api/v1/sales/export?startDate=2026-01-01&endDate=2026-12-31" \
  -H "Authorization: Bearer <token>" \
  --output sales_export.xlsx
```

---

### PUT /{id} — Update Sale *(Super Admin)*
> All fields optional. Stock quantity is adjusted automatically.
```http
PUT http://localhost:8087/api/v1/sales/20000000-0000-0000-0000-000000000001
Authorization: Bearer <token>
Content-Type: application/json

{
  "quantity": 5,
  "date": "2026-06-15"
}
```

---

### DELETE /delete/{id} — Delete Sale *(Super Admin)*
> Restores the sold quantity back to stock and reverses the linked SALE_INCOME till entry.
```http
DELETE http://localhost:8087/api/v1/sales/delete/20000000-0000-0000-0000-000000000001
Authorization: Bearer <token>
```

---

### GET /{id}/audit-trail — Sales Audit Trail *(Super Admin)*
```http
GET http://localhost:8087/api/v1/sales/20000000-0000-0000-0000-000000000001/audit-trail
Authorization: Bearer <token>
```

---

## 5. Debt

**Base path:** `/api/v1/debt`  
> All authenticated roles can add debts and pay debts.  
> **ADMIN or SUPER_ADMIN** required for: update, delete.  
> **SUPER_ADMIN** required for: audit trail.

> **Debt response fields:** `customerName`, `amount` (total owed), `date` (recorded date), `recordedBy`, `lastUpdatedAt`, `lastUpdatedBy`

---

### POST /add — Add Debt
> If a debt already exists for the same customer name, the amount is added to the existing record instead of creating a duplicate.
```http
POST http://localhost:8087/api/v1/debt/add
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerName": "Alice Mutoni",
  "amount": 500.00
}
```

---

### POST /{id}/pay — Pay Debt
> Status updates automatically: `PENDING` → `PARTIALLY_PAID` → `PAID`
```http
POST http://localhost:8087/api/v1/debt/b0000000-0000-0000-0001-000000000003/pay
Authorization: Bearer <token>
Content-Type: application/json

{
  "amountPaid": 200.00
}
```

---

### GET / — All Debts (Paginated)
```http
GET http://localhost:8087/api/v1/debt?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /search — Search by Customer Name
```http
GET http://localhost:8087/api/v1/debt/search?customerName=alice&page=0&size=10
Authorization: Bearer <token>
```

---

### GET /status/{status} — Filter by Status
> Status options: `PENDING`, `PARTIALLY_PAID`, `PAID`
```http
GET http://localhost:8087/api/v1/debt/status/PENDING?page=0&size=10
Authorization: Bearer <token>
```

---

### PUT /update/{id} — Update Debt *(Admin, Super Admin)*
> All fields optional.
```http
PUT http://localhost:8087/api/v1/debt/update/b0000000-0000-0000-0001-000000000003
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerName": "Alice M. Updated",
  "amount": 600.00
}
```

---

### DELETE /delete/{id} — Delete Debt *(Admin, Super Admin)*
```http
DELETE http://localhost:8087/api/v1/debt/delete/b0000000-0000-0000-0001-000000000003
Authorization: Bearer <token>
```

---

### GET /{id}/audit-trail — Debt Audit Trail *(Super Admin)*
```http
GET http://localhost:8087/api/v1/debt/b0000000-0000-0000-0001-000000000003/audit-trail?page=0&size=10
Authorization: Bearer <token>
```

---

## 6. Advance

**Base path:** `/api/v1/advance`  
> All authenticated roles can add and view advances.  
> **ADMIN or SUPER_ADMIN** required for: update, delete.  
> **SUPER_ADMIN** required for: audit trail.

---

### POST /add — Add Advance
> If an advance already exists for the same customer name, the amount is added to the existing record instead of creating a duplicate. The date is always set to today by the server — it cannot be provided by the caller.
```http
POST http://localhost:8087/api/v1/advance/add
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerName": "Bob Kalisa",
  "amount": 150.00
}
```

---

### GET /summary — All Advances Summary (Non-Paginated)
> Returns a simple list of all advances with customer name and amount.  
> Useful for overview dashboards and dropdowns.
```http
GET http://localhost:8087/api/v1/advance/summary
Authorization: Bearer <token>
```
**Response:**
```json
{
  "message": "Advances summary",
  "data": [
    { "customerName": "Patrick Habimana", "amount": 200.00 },
    { "customerName": "Solange Mukamana", "amount": 75.00 }
  ]
}
```

---

### GET /all — All Advances (Paginated)
```http
GET http://localhost:8087/api/v1/advance/all?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /search — Search by Customer Name
```http
GET http://localhost:8087/api/v1/advance/search?customerName=bob&page=0&size=10
Authorization: Bearer <token>
```

---

### PUT /update/{id} — Update Advance *(Admin, Super Admin)*
> All fields optional.
```http
PUT http://localhost:8087/api/v1/advance/update/d0000000-0000-0000-0001-000000000001
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerName": "Bob Kalisa Updated",
  "amount": 200.00
}
```

---

### DELETE /delete/{id} — Delete Advance *(Admin, Super Admin)*
```http
DELETE http://localhost:8087/api/v1/advance/delete/d0000000-0000-0000-0001-000000000001
Authorization: Bearer <token>
```

---

### GET /{id}/audit-trail — Advance Audit Trail *(Super Admin)*
```http
GET http://localhost:8087/api/v1/advance/d0000000-0000-0000-0001-000000000001/audit-trail?page=0&size=10
Authorization: Bearer <token>
```

---

## 7. Till

**Base path:** `/api/v1/till`  
> All till endpoints require **ADMIN or SUPER_ADMIN**.  
> **SUPER_ADMIN** required for: audit trails.

---

### GET /balance — Till Balance (USD + CDF)
```http
GET http://localhost:8087/api/v1/till/balance
Authorization: Bearer <token>
```

---

### GET /balance/usd — Total USD in Till
```http
GET http://localhost:8087/api/v1/till/balance/usd
Authorization: Bearer <token>
```

---

### GET /balance/cdf — Total CDF in Till
```http
GET http://localhost:8087/api/v1/till/balance/cdf
Authorization: Bearer <token>
```

---

### POST /add/transaction — Record a Till Transaction
> `type` options: `SALE_INCOME`, `EXPENSE`, `TILL_TO_BANK`, `FRANC_TO_USD_CONVERSION`  
> `currency` options: `USD`, `CDF`
```http
POST http://localhost:8087/api/v1/till/add/transaction
Authorization: Bearer <token>
Content-Type: application/json

{
  "type": "SALE_INCOME",
  "amount": 300.00,
  "currency": "USD",
  "description": "Cash sale income"
}
```

---

### POST /till-to-bank — Transfer Cash to Bank
```http
POST http://localhost:8087/api/v1/till/till-to-bank
Authorization: Bearer <token>
Content-Type: application/json

{
  "amount": 500.00,
  "currency": "USD",
  "description": "End-of-day bank deposit"
}
```

---

### POST /conversion — Record CDF to USD Conversion
> Enter the CDF amount and the exchange rate — USD received is calculated automatically.  
> `USD received = cdfAmount ÷ exchangeRate` → e.g. `500,000 ÷ 2800 = 178.57 USD`  
> Creates two ledger entries: CDF outflow + USD inflow.
```http
POST http://localhost:8087/api/v1/till/conversion
Authorization: Bearer <token>
Content-Type: application/json

{
  "cdfAmount": 500000.00,
  "exchangeRate": 2800,
  "description": "Exchange at Forex bureau"
}
```

---

### GET /transactions — All Till Transactions (Paginated)
```http
GET http://localhost:8087/api/v1/till/transactions?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /transactions/top5 — Top 5 Recent Transactions
```http
GET http://localhost:8087/api/v1/till/transactions/top5
Authorization: Bearer <token>
```

---

### DELETE /delete/transaction/{id} — Delete Till Transaction *(Admin, Super Admin)*
```http
DELETE http://localhost:8087/api/v1/till/delete/transaction/f0000000-0000-0000-0001-000000000001
Authorization: Bearer <token>
```

---

### GET /transaction/{id}/audit-trail — Till Transaction Audit Trail *(Super Admin)*
```http
GET http://localhost:8087/api/v1/till/transaction/f0000000-0000-0000-0001-000000000001/audit-trail?page=0&size=10
Authorization: Bearer <token>
```

---

### POST /add/expense — Add Expense
> Saves to the expenses table and automatically records a debit transaction in the till.
```http
POST http://localhost:8087/api/v1/till/add/expense
Authorization: Bearer <token>
Content-Type: application/json

{
  "description": "Warehouse monthly rent",
  "amount": 120.00,
  "currency": "USD"
}
```

---

### GET /expenses — All Expenses (Paginated)
```http
GET http://localhost:8087/api/v1/till/expenses?page=0&size=10
Authorization: Bearer <token>
```

---

### GET /expenses/top5 — Top 5 Recent Expenses
```http
GET http://localhost:8087/api/v1/till/expenses/top5
Authorization: Bearer <token>
```

---

### DELETE /delete/expense/{id} — Delete Expense *(Admin, Super Admin)*
```http
DELETE http://localhost:8087/api/v1/till/delete/expense/a7000000-0000-0000-0001-000000000001
Authorization: Bearer <token>
```

---

### GET /expense/{id}/audit-trail — Expense Audit Trail *(Super Admin)*
```http
GET http://localhost:8087/api/v1/till/expense/a7000000-0000-0000-0001-000000000001/audit-trail?page=0&size=10
Authorization: Bearer <token>
```

---

## Demo Data Reference

Use these IDs from the seeded demo data when testing endpoints that require a UUID.

### Users
| UUID | Email | Role |
|---|---|---|
| `00000000-0000-0000-0000-000000000099` | superadmin@dalyda.com | SUPER_ADMIN |
| `00000000-0000-0000-0000-000000000001` | admin@dalyda.com | ADMIN |
| `00000000-0000-0000-0000-000000000002` | user@dalyda.com | USER |

### Stock
| UUID | Code | Name | Qty | Weight |
|---|---|---|---|---|
| `10000000-0000-0000-0000-000000000001` | STK-001 | Cotton Bale Grade A | 120 | 75KG |
| `10000000-0000-0000-0000-000000000002` | STK-002 | Cotton Bale Grade B | 80 | 75KG |
| `10000000-0000-0000-0000-000000000004` | STK-004 | Wool Bale Premium | 60 | 45KG |
| `10000000-0000-0000-0000-000000000005` | STK-005 | Synthetic Fibre Bag | 350 | 45KG |
| `10000000-0000-0000-0000-000000000006` | STK-006 | Linen Bale Standard | 45 | 75KG |

### Sales
| UUID | Code | Date |
|---|---|---|
| `20000000-0000-0000-0000-000000000001` | STK-001 | 2026-05-31 |
| `20000000-0000-0000-0000-000000000002` | STK-002 | 2026-06-01 |
| `20000000-0000-0000-0000-000000000003` | STK-003 | 2026-06-03 |
| `20000000-0000-0000-0000-000000000004` | STK-005 | 2026-06-04 |

### Debts
| UUID | Customer | Status |
|---|---|---|
| `b0000000-0000-0000-0001-000000000001` | Jean-Pierre Mutabazi | PAID |
| `b0000000-0000-0000-0001-000000000002` | Marie Uwimana | PARTIALLY_PAID |
| `b0000000-0000-0000-0001-000000000003` | Emmanuel Nkurunziza | PENDING |
| `b0000000-0000-0000-0001-000000000004` | Claudine Ingabire | PENDING |

### Advances
| UUID | Customer | Amount |
|---|---|---|
| `d0000000-0000-0000-0001-000000000001` | Patrick Habimana | 200.00 |
| `d0000000-0000-0000-0001-000000000002` | Solange Mukamana | 75.00 |

### Till Transactions
| UUID | Type | Currency |
|---|---|---|
| `f0000000-0000-0000-0001-000000000001` | SALE_INCOME | USD |
| `f0000000-0000-0000-0001-000000000005` | EXPENSE | USD |
| `f0000000-0000-0000-0001-000000000007` | TILL_TO_BANK | USD |

### Expenses
| UUID | Description |
|---|---|
| `a7000000-0000-0000-0001-000000000001` | Warehouse monthly rent |
| `a7000000-0000-0000-0001-000000000002` | Transport and loading fees |

---

## Error Reference

All errors return the same format:
```json
{
  "message": "descriptive error message here",
  "data": null
}
```

| Status | Meaning | Common Causes |
|---|---|---|
| `400` | Bad Request | Missing required field, wrong data type, invalid date format, invalid enum value |
| `401` | Unauthorized | Missing token, expired token, wrong email or password |
| `403` | Forbidden | Token is valid but your role is not permitted for this action |
| `404` | Not Found | The UUID or code provided does not exist |
| `409` | Conflict | Duplicate email, insufficient stock, payment exceeds remaining debt balance |
| `500` | Server Error | Unexpected error — check server logs for details |

---

## End-to-End Test Flow

A step-by-step flow to verify the full system is working correctly.

```
Step 1:  POST /api/v1/auth/login
         → Login as superadmin@dalyda.com / password — copy the token

Step 2:  GET  /api/v1/stock/weights
         → Confirm weight options are returned (e.g. KG_45, KG_75)

Step 3:  GET  /api/v1/stock/lookup/STK-001
         → Confirm item name and weight are returned for the code

Step 4:  POST /api/v1/stock/add
         → Add a new stock item with code STK-NEW, quantity 10, weight KG_45

Step 5:  POST /api/v1/sales/add
         → Sell 2 units of STK-NEW at your chosen price (must be >= stock minimum price); stock qty decreases and a SALE_INCOME till entry is created

Step 6:  GET  /api/v1/sales/today/count
         → Confirm count increased

Step 7:  GET  /api/v1/sales/today/amount
         → Confirm amount > 0

Step 8:  GET  /api/v1/sales/code/STK-NEW
         → Confirm the sale appears in the list

Step 9:  POST /api/v1/debt/add
         → Record a customer debt: { "customerName": "Test", "amount": 500.00 }

Step 10: POST /api/v1/debt/{id}/pay   (use id from step 9 — query DB or audit trail)
         → Pay 200.00 — status becomes PARTIALLY_PAID

Step 11: GET  /api/v1/debt/status/PARTIALLY_PAID
         → Confirm the debt appears

Step 12: POST /api/v1/advance/add
         → Record an advance: { "customerName": "Test Customer", "amount": 150.00 }

Step 13: GET  /api/v1/advance/summary
         → Confirm the new advance appears in the summary list

Step 14: POST /api/v1/till/conversion
         → Convert 500,000 CDF at rate 2800 → 178.57 USD

Step 15: GET  /api/v1/till/balance
         → Confirm USD balance increased

Step 16: POST /api/v1/till/add/expense
         → Record an expense: { "description": "rent", "amount": 120.00, "currency": "USD" }

Step 17: GET  /api/v1/till/balance
         → Confirm USD balance decreased

Step 18: GET  /api/v1/stock/{id}/audit-trail?page=0&size=10   (use stock ID from step 4)
         → Confirm the ADD action is recorded

Step 19: GET  /api/v1/sales/export?startDate=2026-01-01&endDate=2026-12-31
         → Download the Excel sales report

Step 20: POST /api/v1/user/registration?role=USER
         → Register a new user — check MailHog for the welcome email

Step 21: POST /api/v1/auth/logout
         → Revoke the token
```
