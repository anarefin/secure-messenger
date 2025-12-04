package com.securemessenger.controller;

import com.securemessenger.dto.MessageDTO;
import com.securemessenger.model.Message;
import com.securemessenger.service.MessageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/send")
    public ResponseEntity<Map<String, Object>> sendMessage(@RequestBody Map<String, String> request,
            Authentication authentication) {
        String senderUsername = authentication.getName();
        String recipientUsername = request.get("recipientUsername");
        String plainText = request.get("plainTextMessage");
        String senderPrivateKey = request.get("senderPrivateKey");

        Message message = messageService.sendMessage(senderUsername, recipientUsername, plainText, senderPrivateKey);

        Map<String, Object> response = new HashMap<>();
        response.put("messageId", message.getMessageId());
        response.put("status", "SENT");
        response.put("encryptedMessage", message.getEncryptedContent());
        response.put("encryptedAESKey", message.getEncryptedAesKey());
        response.put("digitalSignature", message.getDigitalSignature());
        response.put("timestamp", message.getSentAt());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/inbox")
    public ResponseEntity<Page<MessageDTO>> getInbox(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<Message> messages = messageService.getInbox(authentication.getName(),
                PageRequest.of(page, size, Sort.by("sentAt").descending()));
        return ResponseEntity.ok(messages.map(this::convertToDto));
    }

    @GetMapping("/sent")
    public ResponseEntity<Page<MessageDTO>> getSent(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<Message> messages = messageService.getSent(authentication.getName(),
                PageRequest.of(page, size, Sort.by("sentAt").descending()));
        return ResponseEntity.ok(messages.map(this::convertToDto));
    }

    private MessageDTO convertToDto(Message message) {
        MessageDTO dto = new MessageDTO();
        dto.setMessageId(message.getMessageId());
        dto.setSenderUsername(message.getSender().getUsername());
        dto.setRecipientUsername(message.getRecipient().getUsername());
        dto.setEncryptedContent(message.getEncryptedContent());
        dto.setEncryptedAesKey(message.getEncryptedAesKey());
        dto.setDigitalSignature(message.getDigitalSignature());
        dto.setSentAt(message.getSentAt());
        dto.setRead(message.isRead());
        return dto;
    }

    @PostMapping("/verify-signature")
    public ResponseEntity<Map<String, Object>> verifySignature(@RequestBody Map<String, String> request) {
        UUID messageId = UUID.fromString(request.get("messageId"));
        String senderPublicKey = request.get("senderPublicKey");

        boolean isValid = messageService.verifySignature(messageId, senderPublicKey);

        Map<String, Object> response = new HashMap<>();
        response.put("isValid", isValid);
        response.put("verifiedAt", java.time.LocalDateTime.now());

        return ResponseEntity.ok(response);
    }
}
