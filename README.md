# E-commerce Backend

A RESTful E-commerce backend application built with Java and Spring Boot.

The project focuses on building a maintainable backend system following layered architecture and real-world software development practices.

## Tech Stack

- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- PostgreSQL
- Maven
- REST API

## Architecture

The application follows a layered architecture:

- **Controller Layer:** Handles HTTP requests and responses.
- **Service Layer:** Contains business logic.
- **Repository Layer:** Handles database operations.
- **Entity Layer:** Represents database entities.
- **DTO Layer:** Handles API request and response objects.

## Core Features

- [ ] Category Management
- [ ] Product Management
- [ ] Customer Management
- [ ] Shopping Cart
- [ ] Order Management
- [ ] Inventory Management
- [ ] Product Search and Filtering
- [ ] Pagination and Sorting
- [ ] Transaction Management
- [ ] Validation and Global Exception Handling
- [ ] Database Performance Optimization

## Project Structure

```text
src/main/java/com/example/ecommerce/
│
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
├── mapper/
├── exception/
└── specification/
```

The structure will evolve as the project grows.

## Getting Started

### Prerequisites

- Java 21
- Maven
- PostgreSQL

### Setup

1. Clone the repository:

```bash
git clone <repository-url>
```

2. Navigate to the project directory:

```bash
cd ecommerce
```

3. Configure PostgreSQL database credentials in `application.properties`.

4. Run the application:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

## Development Workflow

The project follows a structured development workflow:

- Jira for task management and sprint planning.
- Git and GitHub for version control.
- Feature branches for individual tasks.
- Pull Requests and code reviews.
- Postman for manual API verification.

## Project Scope

This project is developed as a modular monolith.

Payment gateway integration, microservices, and authentication are outside the initial development scope.

Spring Security and JWT will be introduced in a later development phase.
