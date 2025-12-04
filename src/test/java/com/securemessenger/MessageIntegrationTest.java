package com.securemessenger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securemessenger.util.CryptoUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MessageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CryptoUtils cryptoUtils;

    @Test
    void testFullMessageFlow() throws Exception {
        // 1. Register User A (Alice)
        Map<String, String> aliceReg = new HashMap<>();
        aliceReg.put("username", "alice");
        aliceReg.put("password", "password123");
        aliceReg.put("email", "alice@example.com");

        MvcResult aliceResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(aliceReg)))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, String> aliceData = objectMapper.readValue(aliceResult.getResponse().getContentAsString(),
                Map.class);
        String alicePrivateKey = aliceData.get("privateKey");
        String alicePublicKey = aliceData.get("publicKey");

        // 2. Register User B (Bob)
        Map<String, String> bobReg = new HashMap<>();
        bobReg.put("username", "bob");
        bobReg.put("password", "password123");
        bobReg.put("email", "bob@example.com");

        MvcResult bobResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bobReg)))
                .andExpect(status().isOk())
                .andReturn();

        // 3. Login Alice to get Token
        Map<String, String> aliceLogin = new HashMap<>();
        aliceLogin.put("username", "alice");
        aliceLogin.put("password", "password123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(aliceLogin)))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, Object> loginData = objectMapper.readValue(loginResult.getResponse().getContentAsString(),
                Map.class);
        String aliceToken = (String) loginData.get("token");

        // 4. Alice sends message to Bob
        Map<String, String> messageRequest = new HashMap<>();
        messageRequest.put("recipientUsername", "bob");
        messageRequest.put("plainTextMessage", "Hello Bob, this is a secret!");
        messageRequest.put("senderPrivateKey", alicePrivateKey);

        MvcResult sendResult = mockMvc.perform(post("/api/messages/send")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(messageRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andReturn();

        Map<String, Object> messageData = objectMapper.readValue(sendResult.getResponse().getContentAsString(),
                Map.class);
        String messageId = (String) messageData.get("messageId");

        // 5. Login Bob to check inbox
        Map<String, String> bobLogin = new HashMap<>();
        bobLogin.put("username", "bob");
        bobLogin.put("password", "password123");

        MvcResult bobLoginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bobLogin)))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, Object> bobLoginData = objectMapper.readValue(bobLoginResult.getResponse().getContentAsString(),
                Map.class);
        String bobToken = (String) bobLoginData.get("token");

        // 6. Bob checks inbox
        mockMvc.perform(get("/api/messages/inbox")
                .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].messageId").value(messageId));

        // 7. Verify Signature
        Map<String, String> verifyRequest = new HashMap<>();
        verifyRequest.put("messageId", messageId);
        verifyRequest.put("senderPublicKey", alicePublicKey);

        mockMvc.perform(post("/api/messages/verify-signature")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(verifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isValid").value(true));
    }
}
