# PayFlow – Digital Wallet & Payment Management System

A microservices-based digital wallet application built using **Java, Spring Boot, Angular, and MySQL**, supporting secure user authentication, wallet management, and digital money transfers.

## 🎥 Project Demo

[Demo](https://drive.google.com/file/d/1zBkrbrXkteIUJds6uMWA4bpcCheJa1L-/view?usp=sharing)

## 🚀 Key Features

- **User Authentication:** Secure registration and login using JWT authentication.
- **Role-Based Access Control:** Supports Customer, Vendor, and Organization accounts.
- **Wallet Management:** Create and manage different wallet types with INR balances.
- **Money Transfers:** Transfer funds securely between wallets.
- **Recipient Lookup:** Find recipients using their registered email addresses.
- **Idempotent Payments:** Prevent duplicate transactions using unique idempotency keys.
- **Transaction Management:** View payment history and track transaction statuses.
- **Balance Consistency:** Uses database transactions and pessimistic locking to protect wallet balances during concurrent transfers.
- **Payment Status Handling:** Supports Pending, Processing, Completed, and Failed payment states.
- **Interactive Dashboard:** Angular-based interface for managing wallets, payments, and transactions.

## 🛠️ Tech Stack

| Category | Technologies |
|---|---|
| Backend | Java, Spring Boot |
| Frontend | Angular, TypeScript, HTML, CSS, Bootstrap |
| Database | MySQL |
| Security | Spring Security, JWT |
| ORM | Spring Data JPA, Hibernate |
| Architecture | Microservices |
| API | REST APIs |
| Tools | IntelliJ IDEA, VS Code, Postman, Git, GitHub |

## 🏗️ System Architecture

The application follows a microservices architecture with three independent backend services:

| Service | Port | Responsibility |
|---|---:|---|
| Auth Service | 8081 | Registration, login, JWT authentication |
| Wallet Service | 8082 | Wallet creation, balance management, fund transfers |
| Payment Service | 8083 | Payment processing, idempotency, transaction history |
| Angular UI | 4200 | User interface and API integration |

## 🔐 Security & Transaction Reliability

- JWT-based authentication for secured API access.
- Role-based authorization for different account types.
- Internal service-key validation for service-to-service communication.
- Idempotency keys to prevent duplicate payment requests.
- Pessimistic database locking to handle concurrent wallet operations.
- Transactional balance updates to maintain consistency.

## 📌 Future Enhancements

- Email and in-app notification improvements.
- Payment refunds and reversal workflows.
- Automated unit and integration testing.
- Docker-based deployment.
- Cloud deployment and CI/CD integration.
- 
<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/c73f9b79-b6e2-466d-8512-95b6eac8eede" />

<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/f0e8ba8c-4a46-4990-8f8d-c9cd822e05e1" />

<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/ff73a330-6f65-49d9-9faf-663eb265ce3d" />

<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/5537e647-c9ef-4149-94f5-fbed0a92f236" />

<img width="1920" height="1080" alt="image" src="https://github.com/user-attachments/assets/f6caaeef-e0e3-4bab-8b9a-1f7a9581cf4a" />

## 👨‍💻 Developer

**Ashwani Verma**

Java | Spring Boot | Angular | MySQL | Microservices
