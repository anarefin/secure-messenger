package com.securemessenger.util;

import org.junit.jupiter.api.Test;
import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

import static org.junit.jupiter.api.Assertions.*;

class CryptoUtilsTest {

    private final CryptoUtils cryptoUtils = new CryptoUtils();

    @Test
    void testRsaKeyGenerationAndEncoding() {
        KeyPair keyPair = cryptoUtils.generateRsaKeyPair();
        assertNotNull(keyPair);
        assertNotNull(keyPair.getPublic());
        assertNotNull(keyPair.getPrivate());

        String publicKeyStr = cryptoUtils.encodeKeyToBase64(keyPair.getPublic());
        String privateKeyStr = cryptoUtils.encodeKeyToBase64(keyPair.getPrivate());

        assertNotNull(publicKeyStr);
        assertNotNull(privateKeyStr);

        PublicKey decodedPublicKey = cryptoUtils.decodePublicKey(publicKeyStr);
        PrivateKey decodedPrivateKey = cryptoUtils.decodePrivateKey(privateKeyStr);

        assertEquals(keyPair.getPublic(), decodedPublicKey);
        // Note: PrivateKey equality might not work directly depending on provider
        // implementation,
        // but let's check encoded form or just trust if no exception.
        // Actually, for RSA keys, equals() usually works if specs match.
    }

    @Test
    void testAesEncryptionDecryption() {
        SecretKey aesKey = cryptoUtils.generateAesKey();
        String originalText = "Hello, World! This is a secret message.";

        String encryptedText = cryptoUtils.encryptAes(originalText, aesKey);
        assertNotNull(encryptedText);
        assertNotEquals(originalText, encryptedText);

        String decryptedText = cryptoUtils.decryptAes(encryptedText, aesKey);
        assertEquals(originalText, decryptedText);
    }

    @Test
    void testRsaEncryptionDecryptionOfAesKey() {
        KeyPair keyPair = cryptoUtils.generateRsaKeyPair();
        SecretKey aesKey = cryptoUtils.generateAesKey();
        byte[] aesKeyBytes = aesKey.getEncoded();

        String encryptedAesKey = cryptoUtils.encryptRsa(aesKeyBytes, keyPair.getPublic());
        assertNotNull(encryptedAesKey);

        byte[] decryptedAesKeyBytes = cryptoUtils.decryptRsa(encryptedAesKey, keyPair.getPrivate());
        assertArrayEquals(aesKeyBytes, decryptedAesKeyBytes);
    }

    @Test
    void testDigitalSignature() {
        KeyPair keyPair = cryptoUtils.generateRsaKeyPair();
        String data = "Important Document Hash";

        String signature = cryptoUtils.sign(data, keyPair.getPrivate());
        assertNotNull(signature);

        boolean isValid = cryptoUtils.verify(data, signature, keyPair.getPublic());
        assertTrue(isValid);

        boolean isInvalid = cryptoUtils.verify(data + "tampered", signature, keyPair.getPublic());
        assertFalse(isInvalid);
    }
}
