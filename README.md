AuctionPro: Real-Time Bidding & E-Commerce Platform
Overview AuctionPro is a highly concurrent, full-stack online auction platform built with Java 17 and Spring Boot 3. It is designed to handle real-time bidding, secure financial transactions, and complex user role management. This project was developed to demonstrate advanced backend engineering skills, including WebSocket integration for live data synchronization, caching mechanisms with Redis, secure e-wallet integrations, and comprehensive E2E/Stress testing.

It serves as a complete ecosystem where Sellers can list products for auction, Buyers can place real-time bids, and Admins can oversee transactions, user roles, and system analytics.

🚀 Key Features

Real-Time Bidding Engine: Powered by Spring WebSocket & STOMP, allowing users to see bid increments, timer countdowns, and auction results instantly across all connected clients without page reloads.
Digital Wallet & MoMo Payment Integration: A fully functional internal wallet system. Users can deposit or withdraw funds via the MoMo E-Wallet API, utilizing Webhooks (IPN) to process asynchronous payment callbacks securely.
Advanced Role-Based Access Control (RBAC): Secure API routing and UI rendering based on JWT Authentication. Features distinct, fully-featured dashboards for Admin (system analytics, withdrawal approvals), Seller (product & auction lifecycle management), and Buyer (wallet, bid history, won items).
High Concurrency & Data Integrity: Engineered to prevent race conditions during last-second bidding and double-spending during payment checkouts using database indexing and transaction management.
Security & Resiliency: Hardened against common OWASP vulnerabilities (SQLi, XSS, CSRF, IDOR). Implemented Rate Limiting (X-Forwarded-For), payload size restrictions (Anti-DDoS), and robust input validation.
Automated Quality Assurance: Extensive integration and E2E testing using Cypress, covering critical flows like real-time DOM updates, MoMo payment validation, API stress testing, and RBAC authorization limits.

💻 Tech Stack & Tools

Backend: Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, Hibernate
Database & Cache: MySQL 8.0+, Redis (Session & Caching)
Real-time Comms: WebSocket, SockJS, STOMP.js
Frontend: Vanilla JavaScript, HTML5, CSS3, Bootstrap 5, Chart.js, Toastify
Authentication: Stateless JWT (JSON Web Tokens)
Testing & QA: Cypress (E2E, API Logic, Stress Testing, Security payload testing)

💡 Technical Skills Demonstrated

System Architecture: Designing a scalable, real-time auction engine capable of handling simultaneous socket connections and database locking mechanisms.
Third-Party API Integration: Securely handling external financial gateways (MoMo) using HMAC signature verification and webhook processing.
Security-First Engineering: Writing secure, defensive code. The project includes a custom "Warforge" security testing module to actively validate defenses against NoSQLi, JWT forging, BOLA/IDOR, and API rate limiting.
Test-Driven Capabilities: Utilizing Cypress not just for UI clicks, but for intercepting APIs, mocking server responses, and simulating Brute-force/Payload exhaustion attacks.
