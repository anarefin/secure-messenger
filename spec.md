# Project Specification: Secure Message Exchange POC with Digital Signatures

## 1. Project Overview

**Project Name:** SecureMessenger POC  
**Version:** 1.0  
**Technology Stack:** Spring Boot 3.x, JDK 21, REST API  
**Objective:** Develop a proof-of-concept REST API application demonstrating secure message exchange using hybrid encryption (symmetric + asymmetric) with digital signatures for authentication and integrity verification.

---

## 2. Technical Stack Requirements

### Core Technologies
- **JDK:** 21 (with Virtual Threads support)
- **Spring Boot:** 3.2.x or higher
- **Spring Security:** For authentication/authorization
- **Build Tool:** Maven or Gradle
- **Database:** PostgreSQL or H2 (for POC)
- **API Documentation:** SpringDoc OpenAPI 3

### Key Libraries
- **Java Cryptography Architecture (JCA)** - Built-in JDK crypto APIs
- **Bouncy Castle** (optional) - Additional crypto algorithms if needed
- **Jackson** - JSON serialization/deserialization
- **Lombok** - Reduce boilerplate code
- **JUnit 5 + Mockito** - Testing framework

---

## 3. System Architecture

### High-Level Architecture
```
┌─────────────┐          ┌─────────────┐
│   Client A  │          │   Client B  │
│ (Sender)    │          │ (Receiver)  │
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

### Component Architecture
1. **API Layer** - REST endpoints for message operations
2. **Security Layer** - Digital signature and encryption/decryption
3. **Key Management Layer** - RSA key pair generation and storage
4. **Message Service Layer** - Business logic for message handling
5. **Persistence Layer** - Database operations

---

## 4. Functional Requirements

### 4.1 User Management

**FR-1: User Registration**
- System shall allow users to register with unique username
- System shall automatically generate RSA key pair (2048-bit minimum) for each user
- System shall store public key in database
- System shall return private key to user (one-time download/display)
- Private key must never be stored on server

**FR-2: User Authentication**
- System shall implement JWT-based authentication
- Users must authenticate before sending/receiving messages
- JWT tokens shall expire after configurable time (default: 1 hour)

**FR-3: Public Key Retrieval**
- System shall provide endpoint to fetch any user's public key
- Public keys shall be accessible without authentication (public by design)

### 4.2 Message Operations

**FR-4: Send Encrypted Message**
- User shall send message with following inputs:
  - Recipient username
  - Plain text message content
  - Sender's private key (for signing)
- System shall perform following operations:
  1. Hash message content (SHA-256)
  2. Sign hash with sender's private key (RSA signature)
  3. Generate random AES-256 symmetric key
  4. Encrypt message content with AES key
  5. Encrypt AES key with recipient's public key (RSA)
  6. Store: encrypted message + encrypted AES key + digital signature + metadata
- Return message ID and success status

**FR-5: Receive Encrypted Message**
- User shall retrieve messages addressed to them
- System shall return:
  - Encrypted message content
  - Encrypted AES key
  - Digital signature
  - Sender information
  - Timestamp
  - Message ID

**FR-6: Message Decryption (Client-Side)**
- API shall provide endpoint to verify signature server-side
- Client must decrypt message locally using their private key
- System shall provide verification endpoint accepting:
  - Original encrypted message
  - Digital signature
  - Sender's public key
- Return: signature validity (true/false)

**FR-7: Message History**
- Users shall retrieve their sent messages (paginated)
- Users shall retrieve their received messages (paginated)
- Support filtering by: sender, date range, read/unread status

---

## 5. Non-Functional Requirements

### 5.1 Security Requirements

**NFR-1: Cryptographic Standards**
- **Asymmetric Algorithm:** RSA with minimum 2048-bit keys (recommend 4096-bit)
- **Symmetric Algorithm:** AES-256 in GCM mode
- **Hash Algorithm:** SHA-256
- **Signature Algorithm:** SHA256withRSA
- **Random Number Generation:** SecureRandom (cryptographically secure)

**NFR-2: Key Management**
- Private keys MUST NEVER be transmitted to or stored on server
- Public keys stored in database
- Key generation must use secure random number generator
- Support key rotation mechanism (future enhancement)

**NFR-3: Data Protection**
- All REST endpoints must use HTTPS (TLS 1.3)
- Sensitive data in database encrypted at rest
- No plain text messages stored on server
- Implement rate limiting to prevent brute force attacks

**NFR-4: Authentication & Authorization**
- JWT tokens with RS256 signing algorithm
- Role-based access control (RBAC)
- Users can only access their own messages
- Failed authentication attempts logged and monitored

### 5.2 Performance Requirements

**NFR-5: Response Time**
- Message encryption and sending: < 2 seconds
- Message retrieval: < 500ms
- Signature verification: < 100ms
- Support 100 concurrent users (POC scale)

**NFR-6: Scalability**
- Use Virtual Threads (JDK 21) for handling concurrent requests
- Stateless API design for horizontal scaling
- Database connection pooling (HikariCP)

### 5.3 Reliability & Availability

**NFR-7: Error Handling**
- Comprehensive exception handling with proper HTTP status codes
- Detailed error messages (without exposing sensitive info)
- Logging all crypto operations (without logging keys/plaintext)

**NFR-8: Audit Trail**
- Log all message send/receive operations
- Log authentication attempts
- Log key generation events
- Maintain audit log with: timestamp, user, operation, result

---

## 6. API Specifications

### 6.1 Authentication Endpoints

**POST /api/auth/register**
- **Purpose:** Register new user and generate key pair
- **Request Body:**
  ```json
  {
    "username": "string",
    "password": "string",
    "email": "string"
  }
  ```
- **Response:**
  ```json
  {
    "userId": "uuid",
    "username": "string",
    "publicKey": "base64-encoded-string",
    "privateKey": "base64-encoded-string",
    "message": "CRITICAL: Save private key securely. It will not be shown again."
  }
  ```

**POST /api/auth/login**
- **Purpose:** Authenticate user and receive JWT token
- **Request Body:**
  ```json
  {
    "username": "string",
    "password": "string"
  }
  ```
- **Response:**
  ```json
  {
    "token": "jwt-token",
    "expiresIn": 3600,
    "publicKey": "base64-encoded-string"
  }
  ```

### 6.2 Key Management Endpoints

**GET /api/keys/public/{username}**
- **Purpose:** Retrieve user's public key
- **Authentication:** Not required (public keys are public)
- **Response:**
  ```json
  {
    "username": "string",
    "publicKey": "base64-encoded-string",
    "keyAlgorithm": "RSA",
    "keySize": 2048
  }
  ```

### 6.3 Message Endpoints

**POST /api/messages/send**
- **Purpose:** Send encrypted and signed message
- **Authentication:** Required (JWT)
- **Request Body:**
  ```json
  {
    "recipientUsername": "string",
    "plainTextMessage": "string",
    "senderPrivateKey": "base64-encoded-string"
  }
  ```
- **Response:**
  ```json
  {
    "messageId": "uuid",
    "status": "SENT",
    "encryptedMessage": "base64-encoded-string",
    "encryptedAESKey": "base64-encoded-string",
    "digitalSignature": "base64-encoded-string",
    "timestamp": "ISO-8601-datetime"
  }
  ```

**GET /api/messages/inbox**
- **Purpose:** Retrieve received messages
- **Authentication:** Required (JWT)
- **Query Parameters:** page, size, sort
- **Response:**
  ```json
  {
    "content": [
      {
        "messageId": "uuid",
        "senderUsername": "string",
        "encryptedMessage": "base64-encoded-string",
        "encryptedAESKey": "base64-encoded-string",
        "digitalSignature": "base64-encoded-string",
        "timestamp": "ISO-8601-datetime",
        "isRead": false
      }
    ],
    "totalElements": 100,
    "totalPages": 10,
    "currentPage": 0
  }
  ```

**GET /api/messages/sent**
- **Purpose:** Retrieve sent messages
- **Authentication:** Required (JWT)
- **Similar structure to inbox**

**POST /api/messages/verify-signature**
- **Purpose:** Verify digital signature of a message
- **Authentication:** Required (JWT)
- **Request Body:**
  ```json
  {
    "messageId": "uuid",
    "encryptedMessage": "base64-encoded-string",
    "digitalSignature": "base64-encoded-string",
    "senderPublicKey": "base64-encoded-string"
  }
  ```
- **Response:**
  ```json
  {
    "isValid": true,
    "verifiedAt": "ISO-8601-datetime",
    "senderUsername": "string"
  }
  ```

**POST /api/messages/decrypt**
- **Purpose:** Helper endpoint to decrypt message (requires private key)
- **Authentication:** Required (JWT)
- **Request Body:**
  ```json
  {
    "messageId": "uuid",
    "encryptedMessage": "base64-encoded-string",
    "encryptedAESKey": "base64-encoded-string",
    "recipientPrivateKey": "base64-encoded-string"
  }
  ```
- **Response:**
  ```json
  {
    "plainTextMessage": "string",
    "decryptedAt": "ISO-8601-datetime"
  }
  ```

---

## 7. Data Models

### 7.1 User Entity
```
- userId (UUID, Primary Key)
- username (String, Unique, Not Null)
- email (String, Unique, Not Null)
- passwordHash (String, Not Null)
- publicKey (Text, Not Null)
- keyAlgorithm (String, default: RSA)
- keySize (Integer, default: 2048)
- createdAt (Timestamp)
- lastLoginAt (Timestamp)
- isActive (Boolean)
```

### 7.2 Message Entity
```
- messageId (UUID, Primary Key)
- senderId (UUID, Foreign Key -> User)
- recipientId (UUID, Foreign Key -> User)
- encryptedContent (Text, Not Null)
- encryptedAESKey (Text, Not Null)
- digitalSignature (Text, Not Null)
- messageHash (String, SHA-256)
- sentAt (Timestamp)
- readAt (Timestamp, Nullable)
- isRead (Boolean, default: false)
- expiresAt (Timestamp, Nullable)
```

### 7.3 Audit Log Entity
```
- auditId (UUID, Primary Key)
- userId (UUID, Foreign Key -> User)
- operation (String: REGISTER, LOGIN, SEND_MESSAGE, READ_MESSAGE, VERIFY_SIGNATURE)
- status (String: SUCCESS, FAILURE)
- ipAddress (String)
- userAgent (String)
- details (JSON)
- timestamp (Timestamp)
```

---

## 8. Cryptographic Workflow Details

### 8.1 Message Sending Flow
1. **Input Validation:** Validate message content and recipient
2. **Recipient Key Retrieval:** Fetch recipient's public key from database
3. **Message Hashing:** SHA-256 hash of plain text message
4. **Digital Signature Creation:**
   - Sign message hash with sender's private key using RSA
   - Algorithm: SHA256withRSA
5. **Symmetric Key Generation:**
   - Generate random 256-bit AES key using SecureRandom
   - Initialize with GCM mode for authenticated encryption
6. **Message Encryption:**
   - Encrypt plain text message with AES-256-GCM
   - Produces: ciphertext + authentication tag
7. **Key Encryption:**
   - Encrypt AES key with recipient's RSA public key
   - Use OAEP padding (RSA/ECB/OAEPWithSHA-256AndMGF1Padding)
8. **Persistence:**
   - Store encrypted message, encrypted key, signature in database
   - Never store: plain text message, AES key in plain, private keys
9. **Response:** Return message ID and encrypted payload

### 8.2 Message Receiving and Verification Flow
1. **Authentication:** Verify JWT token
2. **Authorization:** Ensure user can only access their messages
3. **Retrieval:** Fetch encrypted messages from database
4. **Response:** Return encrypted data to client

### 8.3 Client-Side Decryption Flow (Guidance)
1. **Key Decryption:**
   - Decrypt AES key using recipient's private key (RSA)
2. **Message Decryption:**
   - Decrypt message content using decrypted AES key
3. **Signature Verification:**
   - Call API verification endpoint OR
   - Client-side: decrypt signature with sender's public key, compare hashes

---

## 9. Configuration Requirements

### 9.1 Application Properties
```
- server.port: 8443 (HTTPS)
- spring.datasource: PostgreSQL configuration
- jwt.secret: RSA key pair for JWT signing
- jwt.expiration: 3600000 (1 hour)
- crypto.rsa.keysize: 2048 (minimum)
- crypto.aes.keysize: 256
- message.max-size: 10KB (configurable)
- rate-limit.requests-per-minute: 60
```

### 9.2 Security Configuration
- HTTPS/TLS 1.3 enforcement
- CORS configuration for allowed origins
- Content Security Policy headers
- HSTS (HTTP Strict Transport Security)
- X-Frame-Options: DENY
- X-Content-Type-Options: nosniff

---

## 10. Implementation Phases

### Phase 1: Foundation (Week 1)
- Setup Spring Boot 3.x with JDK 21 project
- Configure PostgreSQL database
- Implement User entity and repository
- Basic user registration with password hashing
- JWT authentication mechanism

### Phase 2: Cryptography Core (Week 2)
- Implement RSA key pair generation service
- Implement AES encryption/decryption service
- Implement digital signature service (sign/verify)
- Unit tests for all crypto operations
- Key management API endpoints

### Phase 3: Message Operations (Week 3)
- Implement Message entity and repository
- Message sending with hybrid encryption
- Message retrieval APIs
- Signature verification endpoint
- Message decryption helper endpoint

### Phase 4: Security & Quality (Week 4)
- Implement rate limiting
- Audit logging
- Comprehensive error handling
- API documentation (OpenAPI/Swagger)
- Integration tests
- Security testing (OWASP top 10)

### Phase 5: POC Validation (Week 5)
- End-to-end testing
- Performance testing (load testing)
- Security audit
- Documentation finalization
- Demo preparation

---

## 11. Testing Strategy

### 11.1 Unit Tests
- Crypto service methods (encryption, decryption, signing, verification)
- Key generation validation
- Message service business logic
- Input validation
- Error handling

### 11.2 Integration Tests
- REST API endpoint testing
- Database operations
- JWT authentication flow
- End-to-end message send/receive flow

### 11.3 Security Tests
- Test with invalid signatures
- Test with tampered encrypted messages
- Test key size validation
- Test authorization boundaries
- SQL injection prevention
- XSS prevention

### 11.4 Performance Tests
- Concurrent user simulation (100 users)
- Message encryption/decryption throughput
- Database query performance
- Response time under load

---

## 12. Success Criteria

### Technical Success Criteria
1. ✅ Users can register and receive RSA key pairs
2. ✅ Messages are encrypted with AES-256 and signed with RSA
3. ✅ Only recipient can decrypt messages with their private key
4. ✅ Digital signatures are verified correctly
5. ✅ No private keys stored on server
6. ✅ All API endpoints respond within performance targets
7. ✅ 100% pass rate on security tests
8. ✅ Zero critical security vulnerabilities

### Functional Success Criteria
1. ✅ User can send encrypted message to another user
2. ✅ Recipient can retrieve and decrypt message
3. ✅ Signature verification confirms sender authenticity
4. ✅ Tampered messages fail signature verification
5. ✅ Message history is maintained correctly

### Documentation Success Criteria
1. ✅ API documentation complete (OpenAPI spec)
2. ✅ Deployment guide available
3. ✅ Architecture diagrams complete
4. ✅ Crypto workflow documented
5. ✅ Security best practices documented

---

## 13. Risks and Mitigations

### Risk 1: Key Management Complexity
- **Risk:** Users lose private keys, cannot decrypt messages
- **Mitigation:** Clear warnings during registration, key backup guidance

### Risk 2: Performance Bottleneck
- **Risk:** RSA operations are CPU-intensive
- **Mitigation:** Use Virtual Threads (JDK 21), consider async processing

### Risk 3: Security Vulnerabilities
- **Risk:** Crypto implementation flaws
- **Mitigation:** Use standard JCA APIs, security code review, penetration testing

### Risk 4: Scalability Limitations
- **Risk:** Database bottleneck with message storage
- **Mitigation:** Implement pagination, consider message expiration policy

---

## 14. Future Enhancements (Out of Scope for POC)

1. **Key Rotation:** Implement periodic key rotation mechanism
2. **Multi-Device Support:** Allow users to register multiple public keys
3. **Message Expiration:** Auto-delete messages after configurable time
4. **File Attachments:** Support encrypted file uploads
5. **Group Messaging:** Multiple recipients with separate key encryption
6. **Perfect Forward Secrecy:** Implement ephemeral key exchange
7. **Mobile Client:** Native iOS/Android apps
8. **Web UI:** Browser-based interface for message exchange
9. **Notification System:** Email/push notifications for new messages
10. **Message Search:** Full-text search on decrypted messages (client-side)

---

## 15. Deliverables

1. **Source Code:** Spring Boot application with complete implementation
2. **Database Schema:** DDL scripts for PostgreSQL
3. **API Documentation:** OpenAPI 3.0 specification (Swagger UI)
4. **Deployment Guide:** Step-by-step setup instructions
5. **Architecture Document:** System design and component diagrams
6. **Test Reports:** Unit, integration, and security test results
7. **Demo Script:** Step-by-step POC demonstration guide
8. **Presentation:** POC overview and technical deep-dive slides

---

## 16. Timeline

**Total Duration:** 5 weeks

- Week 1: Foundation setup
- Week 2: Cryptography implementation
- Week 3: Message operations
- Week 4: Security hardening
- Week 5: Testing and validation

---

This specification provides a comprehensive blueprint for implementing a production-grade POC demonstrating secure message exchange with digital signatures using Spring Boot and JDK 21.