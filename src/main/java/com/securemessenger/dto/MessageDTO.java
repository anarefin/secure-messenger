package com.securemessenger.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class MessageDTO {
    private UUID messageId;
    private String senderUsername;
    private String recipientUsername;
    private String encryptedContent;
    private String encryptedAesKey;
    private String digitalSignature;
    private LocalDateTime sentAt;
    private boolean isRead;
}
