package com.securemessenger.service;

import com.securemessenger.model.Message;
import com.securemessenger.model.User;
import com.securemessenger.repository.MessageRepository;
import com.securemessenger.repository.UserRepository;
import com.securemessenger.util.CryptoUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final CryptoUtils cryptoUtils;

    public MessageService(MessageRepository messageRepository, UserRepository userRepository, CryptoUtils cryptoUtils) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.cryptoUtils = cryptoUtils;
    }

    @Transactional
    public Message sendMessage(String senderUsername, String recipientUsername, String plainText,
            String senderPrivateKeyStr) {
        User sender = userRepository.findByUsername(senderUsername)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        User recipient = userRepository.findByUsername(recipientUsername)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        // 1. Hash message content (SHA-256)
        String messageHash = hashMessage(plainText);

        // 2. Sign hash with sender's private key
        PrivateKey senderPrivateKey = cryptoUtils.decodePrivateKey(senderPrivateKeyStr);
        String signature = cryptoUtils.sign(messageHash, senderPrivateKey);

        // 3. Generate random AES-256 symmetric key
        SecretKey aesKey = cryptoUtils.generateAesKey();

        // 4. Encrypt message content with AES key
        String encryptedContent = cryptoUtils.encryptAes(plainText, aesKey);

        // 5. Encrypt AES key with recipient's public key
        PublicKey recipientPublicKey = cryptoUtils.decodePublicKey(recipient.getPublicKey());
        String encryptedAesKey = cryptoUtils.encryptRsa(aesKey.getEncoded(), recipientPublicKey);

        // 6. Store
        Message message = new Message();
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setEncryptedContent(encryptedContent);
        message.setEncryptedAesKey(encryptedAesKey);
        message.setDigitalSignature(signature);
        message.setMessageHash(messageHash);

        return messageRepository.save(message);
    }

    public Page<Message> getInbox(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return messageRepository.findByRecipient(user, pageable);
    }

    public Page<Message> getSent(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return messageRepository.findBySender(user, pageable);
    }

    public boolean verifySignature(UUID messageId, String senderPublicKeyStr) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        PublicKey senderPublicKey = cryptoUtils.decodePublicKey(senderPublicKeyStr);
        return cryptoUtils.verify(message.getMessageHash(), message.getDigitalSignature(), senderPublicKey);
    }

    private String hashMessage(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
}
