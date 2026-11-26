# Food Delivery System

A backend Food Delivery System built using Java, Spring Boot, and PostgreSQL. This project is developed as a hands-on system design learning project, evolving from a monolithic application toward a scalable, distributed architecture.

## Technology Stack

- Java 17
- Spring Boot 3.5.6
- Maven
- PostgreSQL
- Spring Data JPA / Hibernate
- Spring Web
- Bean Validation
- Spring Boot Actuator
- JUnit 5 and Mockito
- Docker Compose

## Implemented Features

### 1. User Management
- Create and manage users.
- Retrieve user information.

### 2. Restaurant Management
- Manage restaurant information.
- Track restaurant availability.

### 3. Menu Management
- Manage restaurant menu items.
- Maintain item prices and availability.

### 4. Order Management
- Create and retrieve orders.
- Manage order statuses.
- Support order cancellation.
- Calculate order totals.

### 5. Payment Management
- Support UPI and Cash on Delivery (COD).
- Track payment statuses.
- Handle payment refunds.
- Prevent duplicate successful payments.

### 6. Delivery Partner Management
- Register and manage delivery partners.
- Track partner availability.

### 7. Delivery Management
- Assign delivery partners to orders.
- Track delivery status and timestamps.
- Handle delivery cancellation.
- Synchronize delivery and order statuses.

## Project Architecture

The application currently follows a layered monolithic architecture.

- **Controller:** Handles REST API requests.
- **Service:** Contains business logic.
- **Repository:** Handles database operations.
- **Entity:** Represents database entities.
- **DTO:** Handles request and response data.

## Project Structure

```text
food-delivery-system/
├── docs/
├── src/
│   ├── main/
│   │   ├── java/com/fooddelivery/
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   ├── entity/
│   │   │   ├── dto/
│   │   │   └── config/
│   │   └── resources/
│   └── test/
├── docker-compose.yml
├── pom.xml
├── README.md
└── .gitignore
```

## Database Configuration

The application uses PostgreSQL.

Create the database:

```sql
CREATE DATABASE food_delivery;
```

Configure the database connection using environment variables.

PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="YOUR_POSTGRES_PASSWORD"
```

The default local database configuration uses:

- Host: localhost
- Port: 5433
- Database: food_delivery

Never commit database passwords or other secrets to GitHub.

## Running the Application

Make sure Java 17, Maven, and PostgreSQL are installed.

Clone the repository:

```bash
git clone https://github.com/Pooesh/food-delivery-system.git
cd food-delivery-system
```

Set your database environment variables, then run:

```bash
mvn spring-boot:run
```

The application runs at:

`http://localhost:8080`

## API Documentation

When the application is running:

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health Check: http://localhost:8080/actuator/health

## Automated Testing

The project uses JUnit 5 and Mockito for automated testing.

Currently passing service unit tests:

| Service | Tests |
|---|---:|
| DeliveryService | 12 |
| OrderService | 19 |
| PaymentService | 18 |
| **Total** | **49** |

Run the test suite:

```bash
mvn test
```

## System Design Roadmap

| Phase | Focus |
|---|---|
| 1 | Basic Monolithic Application |
| 2 | Database Scaling and Optimization |
| 3 | Redis and Caching |
| 4 | Kafka and Asynchronous Messaging |
| 5 | High Availability and Scaling |
| 6 | Microservices Architecture |
| 7 | Distributed Systems |
| 8 | Production Readiness and DevOps |

## Project Goal

The goal is to understand and implement real-world backend engineering and system design concepts by gradually evolving a working Food Delivery System into a scalable, production-style distributed application.

---

**Author:** [Poornesh Jana](https://github.com/Pooesh)