package com.zander.appointments.module;

// import org.springframework.security.crypto.bcrypt.BCrypt;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Component;

/**
 * AuthModule — Table Module pattern
 * Handles all password hashing and verification logic.
 * Kept separate since auth logic is not tied to a single table.
 */
@Component
public class AuthModule {

    // ----------------------------------------------------------------
    // Hash a plaintext password using BCrypt
    // Call this before inserting a new user into the DB
    // ----------------------------------------------------------------
    public String hashPassword(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt());
    }

    // ----------------------------------------------------------------
    // Verify a plaintext password against a stored BCrypt hash
    // Returns true if they match, false otherwise
    // ----------------------------------------------------------------
    public boolean verifyPassword(String plainPassword, String storedHash) {
        return BCrypt.checkpw(plainPassword, storedHash);
    }
}
