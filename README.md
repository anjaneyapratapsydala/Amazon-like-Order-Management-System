# Amazon-like Order Management System

A RESTful order-management backend inspired by e-commerce workflows. It provides user registration and login, product and category management, shopping cart operations, inventory tracking, checkout, order lifecycle management, and simulated payments.

Built with Spring Boot 4.1, Java 21, Spring Data JPA, Spring Security, and PostgreSQL. Authentication uses JSON Web Tokens (JWT).

## Features

- User registration and login
- BCrypt password hashing
- Stateless JWT authentication
- Role-based access support (`USER` and `ADMIN`)
- Product and category CRUD operations
- Shopping cart add, update, remove, and clear operations
- Inventory quantity and reservation tracking
- Checkout and order item creation
- Order cancellation and processing lifecycle
- Simulated payments with success and failure scenarios
- Validation and consistent JSON error responses

## Technology Stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 |
| Web | Spring Web MVC |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Security | Spring Security + JWT (JJWT 0.13) |
| Validation | Jakarta Bean Validation |
| Build | Maven |

## Project Structure

```text
src/main/java/com/amazonclone/order_management/
├── config/          # Spring Security configuration
├── controller/      # REST controllers and route definitions
├── dto/             # Request and response objects
├── entity/          # JPA entities and enums
├── exception/       # Global exception handling
├── repository/      # Spring Data repositories
├── security/        # JWT authentication filter
└── service/         # Business logic
```

## Prerequisites

- JDK 21 or newer
- PostgreSQL 13 or newer
- Maven is optional; the included Maven Wrapper can download dependencies

## Database Setup

Create a PostgreSQL database:

```sql
CREATE DATABASE amazon_order_db;
```

The application currently uses the following defaults from `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/amazon_order_db
spring.datasource.username=postgres
spring.datasource.password=tony
```

Update these values for your local PostgreSQL installation. Hibernate is configured with `ddl-auto=update`, so entities are created or updated automatically.

For a safer local setup, externalize secrets and database credentials by supplying environment variables or overriding properties at startup:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/amazon_order_db
spring.datasource.username=your_postgres_user
spring.datasource.password=your_postgres_password
jwt.secret=replace-with-a-long-random-secret
jwt.expiration=3600000
```

## Running the Application

From the repository root:

```bash
./mvnw spring-boot:run
```

Or build and run the JAR:

```bash
./mvnw clean package
java -jar target/order-management-0.0.1-SNAPSHOT.jar
```

The server runs at `http://localhost:8080` by default.

Run tests:

```bash
./mvnw test
```

## Authentication

Register or log in to receive a JWT:

```bash
curl -X POST http://localhost:8080/api/users/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"Password1"}'
```

Example response:

```json
{
  "token": "<jwt>"
}
```

Send the token with protected endpoints:

```http
Authorization: Bearer <jwt>
```

JWT tokens expire after one hour by default (`jwt.expiration=3600000` milliseconds). Registration and login do not require authentication.

## API Overview

Base URL:

```text
http://localhost:8080
```

### Health and Test

| Method | Endpoint | Authentication | Description | Success |
|---|---|---|---|---|
| `GET` | `/api/health` | Public | Check that the application is running | `200` |
| `GET` | `/api/test/protected` | JWT | Verify the authenticated user's identity | `200` |

Example health response:

```text
Order management System is Running
```

### Users

| Method | Endpoint | Authentication | Description | Success |
|---|---|---|---|---|
| `POST` | `/api/users/register` | Public | Register a user | `201` |
| `POST` | `/api/users/login` | Public | Authenticate and receive a JWT | `200` |

Register request:

```json
{
  "name": "Example User",
  "email": "user@example.com",
  "password": "Password1"
}
```

Validation:

- `name` is required.
- `email` is required and must be valid.
- `password` is required and must contain at least 8 characters.

Login request:

```json
{
  "email": "user@example.com",
  "password": "Password1"
}
```

### Categories

| Method | Endpoint | Authentication | Description | Success |
|---|---|---|---|---|
| `POST` | `/api/categories` | Public | Create a category | `201` |
| `GET` | `/api/categories` | Public | List all categories | `200` |

Create-category request:

```json
{
  "name": "Electronics"
}
```

Category response:

```json
{
  "id": 1,
  "name": "Electronics"
}
```

### Products

| Method | Endpoint | Authentication | Description | Success |
|---|---|---|---|---|
| `POST` | `/api/products` | Public | Create one product | `201` |
| `GET` | `/api/products` | Public | List all products | `200` |
| `GET` | `/api/products/{id}` | JWT | Get a product by ID | `200` |
| `POST` | `/api/products/bulk` | JWT | Create multiple products | `201` |
| `DELETE` | `/api/products` | JWT | Delete all products | `204` |

Create-product request:

```json
{
  "name": "Wireless Mouse",
  "description": "A compact wireless mouse",
  "price": 29.99,
  "sku": "WMOUSE-001",
  "categoryId": 1
}
```

Validation:

- `name` is required.
- `price` is required and must be at least `0.01`.
- `sku` is required.
- `categoryId` is required and must reference an existing category.

Bulk request:

```json
[
  {
    "name": "Keyboard",
    "description": "Mechanical keyboard",
    "price": 89.99,
    "sku": "KEY-001",
    "categoryId": 1
  },
  {
    "name": "Monitor",
    "description": "27-inch monitor",
    "price": 299.99,
    "sku": "MON-001",
    "categoryId": 1
  }
]
```

Product response:

```json
{
  "id": 10,
  "name": "Wireless Mouse",
  "description": "A compact wireless mouse",
  "price": 29.99,
  "sku": "WMOUSE-001",
  "categoryId": 1,
  "categoryName": "Electronics"
}
```

### Inventory

| Method | Endpoint | Authentication | Description | Success |
|---|---|---|---|---|
| `POST` | `/api/inventory` | Public | Create inventory for a product | `201` |
| `GET` | `/api/inventory/{productId}` | JWT | Get inventory for a product | `200` |

Create-inventory request:

```json
{
  "productId": 10,
  "quantity": 100
}
```

Inventory response:

```json
{
  "productId": 10,
  "quantity": 100,
  "reservedQuantity": 0,
  "availableQuantity": 100
}
```

`quantity` cannot be negative.

### Cart

All cart endpoints require authentication. The logged-in user's email is taken from the JWT and used to identify the cart.

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/api/cart/items` | Add a product to the cart | `200` |
| `GET` | `/api/cart` | Get the current user's cart | `200` |
| `PUT` | `/api/cart/items/{productId}` | Update a cart item quantity | `200` |
| `DELETE` | `/api/cart/items/{productId}` | Remove a product from the cart | `204` |
| `DELETE` | `/api/cart` | Clear the cart | `204` |

Add-cart-item request:

```json
{
  "productId": 10,
  "quantity": 2
}
```

Update-cart-item request:

```json
{
  "quantity": 3
}
```

Cart response:

```json
{
  "cartId": 5,
  "items": [
    {
      "productId": 10,
      "productName": "Wireless Mouse",
      "unitPrice": 29.99,
      "quantity": 2,
      "lineTotal": 59.98
    }
  ],
  "subtotal": 59.98
}
```

### Orders

Most order endpoints require authentication. `cancel` is configured for `USER` or `ADMIN`, and shipping and delivery are configured for `ADMIN`. The `startProcessing` route is currently not matched by the configuration's `/process` admin rule and therefore falls through to the general authenticated rule.

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/api/orders/checkout` | Create an order from the user's cart | `201` |
| `GET` | `/api/orders` | List the logged-in user's orders | `200` |
| `GET` | `/api/orders/{orderId}` | Get an order owned by the logged-in user | `200` |
| `GET` | `/api/orders/{orderId}/payment` | Get payment details for an order | `200` |
| `PUT` | `/api/orders/{orderId}/cancel` | Cancel an order | `200` |
| `PUT` | `/api/orders/{orderId}/startProcessing` | Move an order into processing | `200` |
| `PUT` | `/api/orders/{orderId}/ship` | Mark an order as shipped | `200` |
| `PUT` | `/api/orders/{orderId}/deliver` | Mark an order as delivered | `200` |

Checkout request:

```json
{
  "shippingAddress": "123 Main Street, Hyderabad, India"
}
```

Checkout clears the cart, validates inventory, reserves stock, and creates the order. The shipping address is required and cannot exceed 500 characters.

Order response:

```json
{
  "orderId": 25,
  "status": "PENDING_PAYMENT",
  "shippingAddress": "123 Main Street, Hyderabad, India",
  "items": [
    {
      "productId": 10,
      "productName": "Wireless Mouse",
      "unitPrice": 29.99,
      "quantity": 2,
      "lineTotal": 59.98
    }
  ],
  "totalAmount": 59.98,
  "createdAt": "2026-12-31T10:15:30Z"
}
```

Supported order statuses:

```text
PENDING_PAYMENT
CONFIRMED
PROCESSING
SHIPPED
DELIVERED
CANCELLED
```

### Payments

Payment endpoints require authentication.

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/api/payments/orders/{orderId}` | Initiate payment for an order | `200` |
| `GET` | `/api/payments/{paymentId}` | Get payment details | `200` |

Payment request:

```json
{
  "paymentMethod": "UPI",
  "simulateSuccess": true
}
```

Supported payment methods:

```text
UPI
CREDIT_CARD
DEBIT_CARD
NET_BANKING
WALLET
```

Payment status values:

```text
PENDING
SUCCESS
FAILED
```

Payment response:

```json
{
  "paymentId": 8,
  "orderId": 25,
  "amount": 59.98,
  "paymentMethod": "UPI",
  "status": "SUCCESS",
  "transactionReference": "TXN-...",
  "createdAt": "2026-12-31T10:16:00Z"
}
```

Set `simulateSuccess` to `false` to simulate a failed payment. A successful payment confirms the order.

## Error Responses

API errors use a consistent JSON structure:

```json
{
  "timestamp": "2026-12-31T10:20:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/products",
  "validationErrors": {
    "price": "Price must be greater than 0"
  }
}
```

Common HTTP status codes:

| Status | Meaning |
|---|---|
| `400` | Invalid request body, enum value, parameter, or validation failure |
| `401` | Missing or invalid JWT |
| `403` | Authenticated user lacks the required role |
| `404` | User, product, category, inventory, order, or payment was not found |
| `409` | Inventory is insufficient or the database constraint is violated |
| `500` | Unexpected server error |

## Security and Current Route Behavior

JWT filtering reads `Authorization: Bearer <token>` and resolves the user by email. Public configuration includes registration, login, health, and the `/error` path.

The security configuration's exact route matching and `/api/orders/{id}/startProcessing` route should be reviewed against the intended role model. In particular, administrative operations that affect order state should be restricted to `ADMIN`, while cancellation should remain available to `USER` and `ADMIN`.
