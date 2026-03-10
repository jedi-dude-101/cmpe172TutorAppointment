package com.zander.appointments.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;

// import org.springframework.security.crypto.bcrypt.BCrypt;
import org.mindrot.jbcrypt.BCrypt;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
public class URLController {
    // currently transaction script model
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/")
    public String home(Model model){
        String sql = """
                SELECT t.TutorID, t.FirstN, t.LastN, t.City, t.Rate,
                       MIN(ps.Subject) AS TopSubject
                FROM Tutor t
                LEFT JOIN ProvidedSubjects ps ON t.TutorID = ps.TutorID
                LEFT JOIN Availability a ON t.TutorID = a.TutorID
                WHERE 1=1
                """;
        List<Object> params = new ArrayList<>();
        sql += " GROUP BY t.TutorID, t.FirstN, t.LastN, t.City, t.Rate";
        List<Map<String, Object>> tutors = jdbcTemplate.queryForList(sql, params.toArray());

        return "home";
    }
    @GetMapping("/login")
    public String login(){
        String storedHash = BCrypt.hashpw("password123", BCrypt.gensalt());
        boolean match = BCrypt.checkpw("password123", storedHash);
        return "login";
    }
    @GetMapping("/createAccount")
    public String createAccount(){
        String hash = BCrypt.hashpw("password123", BCrypt.gensalt());
        return "createaccount";
    }
    @GetMapping("/account")
    public String account(HttpSession session, Model model){
        // Integer userId = (Integer) session.getAttribute("userId");
        // String userType = (String) session.getAttribute("userType");
        // if (userId == null) return "redirect:/login";
        return "account";
    }
    @GetMapping("/appointmentBrowse")
    public String appointmentBrowse(){
        return "appointmentbrowse";
    }


}
