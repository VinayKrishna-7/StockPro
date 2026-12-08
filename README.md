# StockPro

Inventory and Warehouse Management System built with Spring Boot 3, Java 17, React, MySQL 8, Redis, and Apache Kafka.

## Tech Stack

- **Backend**: Java 17, Spring Boot 3, Spring Data JPA, Spring Security (JWT), Redis, Apache Kafka, Swagger
- **Frontend**: React 18, Vite, React Router, Axios
- **Database**: MySQL 8 (H2 in `local` profile)
- **Testing & Ops**: JUnit 5, Mockito, Docker Compose

## Quick Start

### Docker Compose
```bash
docker compose up --build
```
- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### Local Development
**Backend (H2 local profile):**
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```
**Frontend:**
```bash
cd frontend
npm install
npm run dev
```

## Authentication

Open the application and create your first user account via **Create one** on the sign-in page (the first registered user is automatically assigned the `ADMIN` role), then sign in with your credentials.
