package com.securemessenger.controller;

import com.securemessenger.model.User;
import com.securemessenger.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/keys")
public class KeyManagementController {

    private final UserRepository userRepository;

    public KeyManagementController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/public/{username}")
    public ResponseEntity<Map<String, Object>> getPublicKey(@PathVariable String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Map<String, Object> response = new HashMap<>();
        response.put("username", user.getUsername());
        response.put("publicKey", user.getPublicKey());
        response.put("keyAlgorithm", user.getKeyAlgorithm());
        response.put("keySize", user.getKeySize());

        return ResponseEntity.ok(response);
    }
}
