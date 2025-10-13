package com.hospital.util;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class TestBCryptPassword {

    @Test
    public void testPasswordHash() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        String rawPassword = "password123";
        String storedHash = "$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC";

        System.out.println("================================");
        System.out.println("Testing BCrypt password hash");
        System.out.println("================================");
        System.out.println("Raw password: " + rawPassword);
        System.out.println("Stored hash:  " + storedHash);
        System.out.println();

        boolean matches = encoder.matches(rawPassword, storedHash);
        System.out.println("Password matches: " + matches);
        System.out.println();

        if (!matches) {
            System.out.println("❌ Hash does NOT match!");
            System.out.println();
            System.out.println("Generating NEW correct hash for 'password123':");
            String newHash = encoder.encode(rawPassword);
            System.out.println(newHash);
            System.out.println();
            System.out.println("SQL to update database:");
            System.out.println("UPDATE employee SET password='" + newHash + "' WHERE username='admin';");
        } else {
            System.out.println("✅ Hash is CORRECT!");
        }
        System.out.println("================================");
    }
}
