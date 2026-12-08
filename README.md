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

## Demo Accounts

Default password for all seeded roles: `Password@123`

- `admin` (Administrator)
- `manager` (Warehouse Manager)
- `staff` (Inventory Staff)
- `buyer` (Purchase Manager)
