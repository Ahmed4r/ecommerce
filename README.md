# E-Commerce Backend & Admin Dashboard

A full-stack E-Commerce REST API built with **Java 21**, **Spring Boot**, **Spring Data JPA**, **Hibernate**, and **PostgreSQL**, paired with a lightweight **HTML / CSS / JavaScript** admin dashboard.

## Tech Stack

- **Backend:** Java 21, Spring Boot, Spring Web, Spring Data JPA, Hibernate, Bean Validation
- **Database:** PostgreSQL
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (Fetch API)
- **Build Tool:** Maven

## Features

- **Category Management:** Full CRUD with unique category names and automatic timestamps.
- **Product Management:**
  - Full CRUD with Bean Validation (`@NotBlank`, `@PositiveOrZero`, `@Size`).
  - Optimized update logic: skips unnecessary `UPDATE` statements when the incoming data matches the existing entity, reducing DB load and avoiding redundant `@PreUpdate` triggers.
  - Pagination & sorting (`pageNumber`, `pageSize`, `sortBy`, `direction`).
  - Dynamic filtering & search using **JPA Specifications** (filter by name, price range, and category).
- **Customer Management:** Full CRUD with email validation and uniqueness.
- **Inventory Management:** Track and update product stock levels (`OneToOne` with `Product`).
- **Cart & Cart Items:**
  - Create carts per customer.
  - Add, view, update quantity, and remove cart items.
  - Stock validation against `Inventory` (`InsufficientStockException`).
- **Order Management:** Create orders per customer, update order status, and manage order items.
- **Global Exception Handling:** Centralized `@RestControllerAdvice` returning structured JSON error responses (`404 Not Found`, `400 Bad Request`, `409 Conflict`).

## API Endpoints

| Module | Base Path | Highlights |
|---|---|---|
| Categories | `/api/v1/category` | `GET /getAllCategory`, `GET /getCategoryById/{id}`, `POST /addCategory`, `PUT /updateCategory/{id}`, `DELETE /deleteCategory/{categoryId}` |
| Products | `/api/v1/products` | `GET` (paginated), `GET /search` (JPA Specifications), `GET /category/{categoryId}`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Customers | `/api/v1/customers` | `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Inventory | `/api/v1/inventory` | `GET`, `GET /{id}`, `GET /product/{productId}`, `POST`, `PUT /{id}?quantity=...`, `DELETE /{id}` |
| Carts | `/api/v1/carts` | `GET`, `GET /{id}`, `GET /customer/{customerId}`, `POST /customer/{customerId}`, `GET /{cartId}/items`, `POST /{cartId}/items`, `PUT /{cartId}/items/{itemId}?quantity=...`, `DELETE /{cartId}/items/{itemId}` |
| Orders | `/api/v1/orders` | `GET`, `GET /{id}`, `GET /customer/{customerId}`, `POST /customer/{customerId}`, `PUT /{id}/status?status=...`, `DELETE /{id}` |

## Getting Started

### Prerequisites
- Java 21+
- PostgreSQL running on `localhost:5432` with database `ecommerce_db`

### Run the Application
```bash
./mvnw spring-boot:run
```
*(On Windows PowerShell: `.\mvnw.cmd spring-boot:run`)*

Then open **`http://localhost:8080/`** in your browser to use the Admin Dashboard.
