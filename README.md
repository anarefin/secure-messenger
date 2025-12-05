# Secure Messenger POC

A proof-of-concept REST API application demonstrating secure message exchange using hybrid encryption (symmetric + asymmetric) with digital signatures for authentication and integrity verification.

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Security Implementation](#security-implementation)
- [Getting Started](#getting-started)
- [API Documentation](#api-documentation)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Configuration](#configuration)
- [Contributing](#contributing)

## 🎯 Overview

This project implements a secure messaging system where:
- Messages are encrypted using **AES-256** symmetric encryption
- AES keys are encrypted using **RSA-2048** asymmetric encryption
- Messages are digitally signed using **SHA256withRSA** for authenticity and integrity
- Private keys are **never stored on the server**
- Users authenticate via **JWT tokens**

## ✨ Features

### Core Functionality
- **User Registration & Authentication**: JWT-based authentication with automatic RSA key pair generation
- **Secure Message Exchange**: Hybrid encryption combining AES-256 and RSA-2048
- **Digital Signatures**: Message signing and verification for authenticity
- **Message Inbox**: Retrieve encrypted messages with pagination support
- **Public Key Management**: Retrieve any user's public key for encryption

### Security Features
- 🔐 End-to-end encryption using industry-standard algorithms
- ✍️ Digital signatures for message authenticity and integrity
- 🔑 Client-side private key management (never transmitted to server)
- 🛡️ JWT-based authentication and authorization
- 📝 Comprehensive audit logging
- 🚫 Protection against message tampering

## 🛠 Technology Stack

- **Java**: JDK 21 with Virtual Threads support
- **Framework**: Spring Boot 3.5.8
- **Security**: Spring Security with JWT authentication
- **Database**: H2 (in-memory for POC)
- **Build Tool**: Maven
- **Documentation**: SpringDoc OpenAPI 3
- **Cryptography**: Java Cryptography Architecture (JCA)

### Key Dependencies
- Spring Boot Starter Web
- Spring Boot Starter Security
- Spring Boot Starter Data JPA
- JJWT (JSON Web Token) 0.12.3
- Lombok
- H2 Database
- SpringDoc OpenAPI

## 🏗 Architecture

```
┌─────────────┐          ┌─────────────┐
│   Client A  │          │   Client B  │
│  (Sender)   │          │ (Receiver)  │
└──────┬──────┘          └──────┬──────┘
       │                         │
       │  POST /api/messages     │
       │  GET /api/messages      │
       │                         │
       └────────┬────────────────┘
                │
       ┌────────▼────────┐
       │   REST API      │
       │   Layer         │
       └────────┬────────┘
                │
       ┌────────▼────────┐
       │  Service Layer  │
       │  - Crypto Svc   │
       │  - Message Svc  │
       │  - Key Mgmt Svc │
       └────────┬────────┘
                │
       ┌────────▼────────┐
       │  Repository     │
       │  Layer          │
       └────────┬────────┘
                │
       ┌────────▼────────┐
       │   Database      │
       │  - Users        │
       │  - Messages     │
       │  - Public Keys  │
       └─────────────────┘
```

## 🔒 Security Implementation

### Message Sending Flow

1. **Hash Message**: Generate SHA-256 hash of plaintext message
2. **Sign Hash**: Sign hash with sender's private key (RSA)
3. **Generate AES Key**: Create random 256-bit AES key
4. **Encrypt Message**: Encrypt plaintext with AES-256-GCM
5. **Encrypt AES Key**: Encrypt AES key with recipient's RSA public key
6. **Store**: Save encrypted message, encrypted key, and signature

### Cryptographic Standards

- **Asymmetric Encryption**: RSA-2048 (minimum)
- **Symmetric Encryption**: AES-256 in GCM mode
- **Hash Algorithm**: SHA-256
- **Signature Algorithm**: SHA256withRSA
- **Random Number Generation**: SecureRandom (cryptographically secure)

### Key Management

- ✅ RSA key pairs generated during user registration
- ✅ Public keys stored in database
- ✅ Private keys returned once to user (never stored on server)
- ✅ Users responsible for secure private key storage

## 🚀 Getting Started

### Prerequisites

- JDK 21 or higher
- Maven 3.6+
- Postman (for API testing)

### Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd security-poc
   ```

2. **Build the project**
   ```bash
   ./mvnw clean install
   ```

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```

4. **Access the application**
   - API Base URL: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - H2 Console: `http://localhost:8080/h2-console`

### Quick Start Example

1. **Register two users** (Alice and Bob)
2. **Login** to get JWT tokens
3. **Send encrypted message** from Alice to Bob
4. **Retrieve message** from Bob's inbox
5. **Verify signature** to ensure authenticity
6. **Decrypt message** using Bob's private key

See [testing_guide.md](testing_guide.md) for detailed step-by-step instructions.

## 📚 API Documentation

### Authentication Endpoints

#### Register User
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "alice",
  "password": "SecurePass123!",
  "email": "alice@example.com"
}
```

**Response**: Returns `userId`, `publicKey`, and `privateKey` (⚠️ save private key securely!)

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "alice",
  "password": "SecurePass123!"
}
```

**Response**: Returns JWT `token` and `publicKey`

### Key Management Endpoints

#### Get Public Key
```http
GET /api/keys/public/{username}
```

**Response**: Returns user's public key (no authentication required)

### Message Endpoints

#### Send Encrypted Message
```http
POST /api/messages/send
Authorization: Bearer <jwt-token>
Content-Type: application/json

{
  "recipientUsername": "bob",
  "plainTextMessage": "Hello Bob, this is a secret message!",
  "senderPrivateKey": "<base64-encoded-private-key>"
}
```

**Response**: Returns `messageId`, `encryptedMessage`, `encryptedAESKey`, and `digitalSignature`

#### Get Inbox
```http
GET /api/messages/inbox?page=0&size=10
Authorization: Bearer <jwt-token>
```

**Response**: Returns paginated list of received messages

#### Get Sent Messages
```http
GET /api/messages/sent?page=0&size=10
Authorization: Bearer <jwt-token>
```

**Response**: Returns paginated list of sent messages

#### Verify Signature
```http
POST /api/messages/verify-signature
Authorization: Bearer <jwt-token>
Content-Type: application/json

{
  "messageId": "<uuid>",
  "encryptedMessage": "<base64-string>",
  "digitalSignature": "<base64-string>",
  "senderPublicKey": "<base64-string>"
}
```

**Response**: Returns `isValid` (true/false)

#### Decrypt Message
```http
POST /api/messages/decrypt
Authorization: Bearer <jwt-token>
Content-Type: application/json

{
  "messageId": "<uuid>",
  "encryptedMessage": "<base64-string>",
  "encryptedAESKey": "<base64-string>",
  "recipientPrivateKey": "<base64-string>"
}
```

**Response**: Returns decrypted `plainTextMessage`

For complete API documentation, visit the Swagger UI at `http://localhost:8080/swagger-ui.html` when the application is running.

## 🧪 Testing

### Using Postman Collection

1. **Import Collection**: Import `secure_messenger_postman_collection.json` into Postman
2. **Run Tests**: Execute requests in order (collection uses variables to chain requests)
3. **Verify Results**: Check response codes and signatures

See [testing_guide.md](testing_guide.md) for comprehensive testing instructions including:
- Success path testing
- Failure scenario testing
- Security validation
- Troubleshooting tips

### Test Scenarios Covered

✅ User registration with key generation  
✅ User authentication and JWT token issuance  
✅ Public key retrieval  
✅ Encrypted message sending  
✅ Message inbox retrieval  
✅ Digital signature verification  
✅ Message decryption  
✅ Invalid signature detection  
✅ Unauthorized access prevention  
✅ Duplicate user registration handling  

## 📁 Project Structure

```
src/main/java/com/securemessenger/
├── SecureMessengerApplication.java   # Main application entry point
├── config/
│   └── SecurityConfig.java           # Security and JWT configuration
├── controller/
│   ├── AuthController.java           # Authentication endpoints
│   ├── KeyController.java            # Public key management
│   └── MessageController.java        # Message operations
├── dto/
│   └── request/                      # Request DTOs
│       ├── LoginRequest.java
│       ├── RegisterRequest.java
│       ├── SendMessageRequest.java
│       └── ...
├── model/
│   ├── User.java                     # User entity
│   └── Message.java                  # Message entity
├── repository/
│   ├── UserRepository.java           # User data access
│   └── MessageRepository.java        # Message data access
├── security/
│   ├── JwtAuthenticationFilter.java  # JWT filter
│   ├── JwtTokenProvider.java         # JWT token utilities
│   └── UserDetailsServiceImpl.java   # User details service
├── service/
│   ├── CryptoService.java            # Cryptographic operations
│   └── MessageService.java           # Message business logic
└── util/
    └── KeyUtils.java                 # Key conversion utilities
```

## ⚙️ Configuration

### Application Properties

Key configuration properties in `application.properties`:

```properties
# Server Configuration
server.port=8080

# Database Configuration (H2)
spring.datasource.url=jdbc:h2:mem:securedb
spring.h2.console.enabled=true

# JWT Configuration
jwt.secret=<your-secret-key>
jwt.expiration=3600000

# Logging
logging.level.com.securemessenger=DEBUG
```

### Security Configuration

- JWT token expiration: 1 hour (configurable)
- RSA key size: 2048 bits (minimum)
- AES key size: 256 bits
- Message max size: 10KB (configurable)

## 🔐 Security Best Practices

### For Users
- ⚠️ **Save your private key securely** - it's shown only once during registration
- 🔒 Never share your private key with anyone
- 🔑 Use strong passwords for your account
- 📱 Store private keys in secure password managers or hardware security modules

### For Developers
- ✅ All cryptographic operations use standard JCA APIs
- ✅ Private keys are never logged or stored on server
- ✅ All endpoints use proper authentication and authorization
- ✅ Input validation on all API endpoints
- ✅ Secure random number generation for keys
- ✅ Proper error handling without exposing sensitive information

## 📖 Additional Documentation

- [spec.md](spec.md) - Complete project specification and requirements
- [testing_guide.md](testing_guide.md) - Detailed testing instructions
- [secure_messenger_postman_collection.json](secure_messenger_postman_collection.json) - Postman API collection

## 🚧 Known Limitations (POC Scope)

- Uses H2 in-memory database (data lost on restart)
- No key rotation mechanism
- No message expiration/cleanup
- No file attachment support
- No group messaging
- Single device per user
- No perfect forward secrecy

## 🔮 Future Enhancements

- Key rotation mechanism
- Multi-device support
- Message expiration and auto-deletion
- File attachment encryption
- Group messaging
- Perfect forward secrecy
- Mobile client applications
- Web UI interface
- Push notifications

## 📝 License

This is a proof-of-concept project for educational and demonstration purposes.

## 👥 Contributing

This is a POC project. For production use, consider:
- Implementing persistent database (PostgreSQL)
- Adding comprehensive logging and monitoring
- Implementing rate limiting
- Adding HTTPS/TLS support
- Conducting security audit
- Implementing key backup and recovery mechanisms

## 📞 Support

For issues or questions, please refer to:
- Project specification: [spec.md](spec.md)
- Testing guide: [testing_guide.md](testing_guide.md)
- API documentation: Swagger UI at `/swagger-ui.html`

---

**⚠️ Important Security Notice**: This is a proof-of-concept application. For production use, conduct thorough security audits, implement additional security measures, and follow industry best practices for cryptographic key management and secure communication.
