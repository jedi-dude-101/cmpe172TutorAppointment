package com.zander.appointments.module;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * TutorModule — Table Module pattern
 * Handles all business logic and queries for the Tutor
 * and ProvidedSubjects tables.
 */
@Component
public class TutorModule {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ----------------------------------------------------------------
    // Find a single tutor by ID
    // ----------------------------------------------------------------
    public Map<String, Object> findById(int tutorId) {
        return jdbcTemplate.queryForMap(
            "SELECT * FROM Tutor WHERE TutorID = ?", tutorId
        );
    }

    // ----------------------------------------------------------------
    // Find a tutor by username (used for login)
    // ----------------------------------------------------------------
    public Map<String, Object> findByUsername(String username) {
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
            "SELECT * FROM Tutor WHERE Username = ?", username
        );
        return results.isEmpty() ? null : results.get(0);
    }

    // ----------------------------------------------------------------
    // Check if a username is already taken
    // ----------------------------------------------------------------
    public boolean usernameExists(String username) {
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
            "SELECT TutorID FROM Tutor WHERE Username = ?", username
        );
        return !results.isEmpty();
    }

    // ----------------------------------------------------------------
    // Insert a new tutor
    // ----------------------------------------------------------------
    public void createTutor(String firstName, String mi, String lastName,
                            String city, double rate, String username,
                            String passwordHash) {
        jdbcTemplate.update(
            """
            INSERT INTO Tutor (FirstN, MI, LastN, City, Rate, Rating, Username, PasswordHash)
            VALUES (?, ?, ?, ?, ?, 0.0, ?, ?)
            """,
            firstName, mi, lastName, city, rate, username, passwordHash
        );
    }

    // ----------------------------------------------------------------
    // Search tutors with optional filters
    // Returns each tutor with their top subject from ProvidedSubjects
    // ----------------------------------------------------------------
    public List<Map<String, Object>> search(String subject, String city,
                                            String day,    String time) {
        String sql = """
                SELECT t.TutorID, t.FirstN, t.LastN, t.City, t.Rate,
                       MIN(ps.Subject) AS TopSubject
                FROM Tutor t
                LEFT JOIN ProvidedSubjects ps ON t.TutorID = ps.TutorID
                LEFT JOIN Availability a      ON t.TutorID = a.TutorID
                WHERE 1=1
                """;

        List<Object> params = new ArrayList<>();

        if (subject != null && !subject.isEmpty()) {
            sql += " AND ps.Subject = ?";
            params.add(subject);
        }
        if (city != null && !city.isEmpty()) {
            sql += " AND t.City = ?";
            params.add(city);
        }
        if (day != null && !day.isEmpty()) {
            sql += " AND a.Day = ?";
            params.add(day);
        }
        if (time != null && !time.isEmpty()) {
            sql += " AND a.StartTime <= ? AND a.EndTime >= ?";
            params.add(time);
            params.add(time);
        }

        sql += " GROUP BY t.TutorID, t.FirstN, t.LastN, t.City, t.Rate";

        return jdbcTemplate.queryForList(sql, params.toArray());
    }

    // ----------------------------------------------------------------
    // Get all subjects for a tutor
    // ----------------------------------------------------------------
    public List<Map<String, Object>> getSubjects(int tutorId) {
        return jdbcTemplate.queryForList(
            "SELECT Subject FROM ProvidedSubjects WHERE TutorID = ?", tutorId
        );
    }
    // ----------------------------------------------------------------
    // Add subjects for a tutor
    // ----------------------------------------------------------------
    public void updateSubjects(int tutorId, List<String> subjects){
        // Clear existing subjects first
        jdbcTemplate.update("DELETE FROM ProvidedSubjects WHERE TutorID = ?", tutorId);

        // Insert new ones
        for (String subject : subjects) {
            jdbcTemplate.update(
                    "INSERT INTO ProvidedSubjects (TutorID, Subject) VALUES (?, ?)",
                    tutorId, subject
            );
        }
    }
}
