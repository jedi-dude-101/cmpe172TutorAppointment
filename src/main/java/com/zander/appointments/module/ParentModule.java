package com.zander.appointments.module;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * ParentModule — Table Module pattern
 * Handles all business logic and queries for the Parent table.
 */
@Component
public class ParentModule {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ----------------------------------------------------------------
    // Find a single parent by ID
    // ----------------------------------------------------------------
    public Map<String, Object> findById(int parentId) {
        return jdbcTemplate.queryForMap(
            "SELECT * FROM Parent WHERE ParentID = ?", parentId
        );
    }

    // ----------------------------------------------------------------
    // Find a parent by username (used for login)
    // ----------------------------------------------------------------
    public Map<String, Object> findByUsername(String username) {
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
            "SELECT * FROM Parent WHERE Username = ?", username
        );
        return results.isEmpty() ? null : results.get(0);
    }

    // ----------------------------------------------------------------
    // Check if a username is already taken
    // ----------------------------------------------------------------
    public boolean usernameExists(String username) {
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
            "SELECT ParentID FROM Parent WHERE Username = ?", username
        );
        return !results.isEmpty();
    }

    // ----------------------------------------------------------------
    // Insert a new parent
    // ----------------------------------------------------------------
    public void createParent(String fullName, String city,
                             String username, String passwordHash) {
        jdbcTemplate.update(
            """
            INSERT INTO Parent (Name, City, Username, PasswordHash)
            VALUES (?, ?, ?, ?)
            """,
            fullName, city, username, passwordHash
        );
    }
}
