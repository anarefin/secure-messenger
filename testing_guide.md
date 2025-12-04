# Secure Messenger POC - Testing Guide

This guide provides step-by-step instructions on how to test the Secure Messenger POC application using the provided Postman collection.

## Prerequisites

1.  **Java 21**: Ensure JDK 21 is installed.
2.  **Maven**: Ensure Maven is installed.
3.  **Postman**: Install Postman to import and run the collection.
4.  **Running Application**: The Spring Boot application must be running locally.

## 1. Start the Application

Open a terminal in the project root directory and run:

```bash
./mvnw spring-boot:run
```

Wait for the application to start. You should see a log message indicating the application has started on port `8080`.

## 2. Import Postman Collection

1.  Open Postman.
2.  Click **Import**.
3.  Drag and drop the `secure_messenger_postman_collection.json` file (located in your artifacts directory) or select it manually.
4.  You should see a new collection named **Secure Messenger POC**.

## 3. Testing Workflow (Success Path)

The collection is designed to be run in order. It uses environment variables to automatically pass data (tokens, keys) between requests.

### Step 1: Register Users
1.  **Open Request:** `Auth / Register User A (Sender)`
    *   **Body:** Creates user "alice".
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`. JSON containing `userId`, `publicKey`, and `privateKey`.
    *   *Note:* The `privateKey` is automatically saved to a Postman variable `sender_private_key`.

2.  **Open Request:** `Auth / Register User B (Recipient)`
    *   **Body:** Creates user "bob".
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`.
    *   *Note:* "bob" details are saved to variables.

### Step 2: Login
1.  **Open Request:** `Auth / Login User A`
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK` with a JWT `token`.
    *   *Note:* Token is saved as `auth_token`.

2.  **Open Request:** `Auth / Login User B`
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK` with a JWT `token`.
    *   *Note:* Token is saved as `auth_token_b`.

### Step 3: Public Key Retrieval
1.  **Open Request:** `Keys / Get Public Key (Bob)`
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`. Returns Bob's public key.

### Step 4: Send Secure Message
1.  **Open Request:** `Messages / Send Message (Alice -> Bob)`
    *   **Headers:** Authorization header is automatically set to Alice's token.
    *   **Body:**
        *   `recipientUsername`: "bob" (from variable)
        *   `plainTextMessage`: "Hello Bob..."
        *   `senderPrivateKey`: Alice's private key (from variable)
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`. Returns `messageId`, `encryptedMessage`, `encryptedAESKey`, `digitalSignature`.
    *   *Note:* `messageId` is saved to variable.

### Step 5: Check Inbox
1.  **Open Request:** `Messages / Get Inbox (Bob)`
    *   **Headers:** Authorization header is automatically set to Bob's token.
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`. Returns a list of messages. You should see the message Alice just sent.

### Step 6: Verify Signature
1.  **Open Request:** `Messages / Verify Signature`
    *   **Body:** Uses `messageId` and `senderPublicKey` (Alice's).
    *   **Send:** Click Send.
    *   **Expected Response:** `200 OK`. JSON with `"isValid": true`.

## 4. Testing Failure Scenarios

To verify security, try these manual modifications:

### Scenario A: Send with Invalid Private Key
1.  Go to `Messages / Send Message`.
2.  Modify the body: Change `senderPrivateKey` to a random string or a different key.
3.  **Expected Result:** `500 Internal Server Error` (or 400 depending on validation), as the signature generation will fail or the key won't decode.

### Scenario B: Verify with Wrong Public Key
1.  Go to `Messages / Verify Signature`.
2.  Modify the body: Change `senderPublicKey` to Bob's public key instead of Alice's.
3.  **Expected Result:** `200 OK` but with `"isValid": false`.

### Scenario C: Access Inbox without Token
1.  Go to `Messages / Get Inbox (Bob)`.
2.  In the **Auth** tab, select "No Auth".
3.  **Expected Result:** `403 Forbidden` or `401 Unauthorized`.

### Scenario D: Register Existing User
1.  Go to `Auth / Register User A`.
2.  Send the request again (Alice already exists).
3.  **Expected Result:** `500 Internal Server Error` (or 400) with message "Username is already taken!".

## Troubleshooting

*   **Connection Refused:** Ensure the app is running on port 8080.
*   **Variables not working:** Check the "Tests" tab in the previous request to ensure the script ran and variables were set. You can view current variables in Postman by clicking the "Eye" icon in the top right.
