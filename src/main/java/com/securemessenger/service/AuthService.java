package com.securemessenger.service;

import com.securemessenger.model.User;
import com.securemessenger.repository.UserRepository;
import com.securemessenger.security.JwtTokenProvider;
import com.securemessenger.util.CryptoUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final CryptoUtils cryptoUtils;

    public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository,
            PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider, CryptoUtils cryptoUtils) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.cryptoUtils = cryptoUtils;
    }

    public Map<String, String> login(String username, String password) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);

        User user = userRepository.findByUsername(username).orElseThrow();

        Map<String, String> response = new HashMap<>();
        response.put("token", jwt);
        response.put("expiresIn", "3600");
        response.put("publicKey", user.getPublicKey());
        return response;
    }

    @Transactional
    public Map<String, String> register(String username, String password, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username is already taken!");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email is already in use!");
        }

        // Generate RSA Key Pair
        KeyPair keyPair = cryptoUtils.generateRsaKeyPair();
        String publicKey = cryptoUtils.encodeKeyToBase64(keyPair.getPublic());
        String privateKey = cryptoUtils.encodeKeyToBase64(keyPair.getPrivate());

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setPublicKey(publicKey);

        userRepository.save(user);

        Map<String, String> response = new HashMap<>();
        response.put("userId", user.getUserId().toString());
        response.put("username", user.getUsername());
        response.put("publicKey", publicKey);
        response.put("privateKey", privateKey);
        response.put("message", "CRITICAL: Save private key securely. It will not be shown again.");

        return response;
    }
}
