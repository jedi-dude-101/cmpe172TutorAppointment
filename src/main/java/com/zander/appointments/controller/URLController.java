package com.zander.appointments.controller;

import com.zander.appointments.exception.OverlapException;
import com.zander.appointments.module.AppointmentModule;
import com.zander.appointments.module.AuthModule;
import com.zander.appointments.module.ParentModule;
import com.zander.appointments.module.TutorModule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class URLController {

    @Autowired private TutorModule       tutorModule;
    @Autowired private ParentModule      parentModule;
    @Autowired private AppointmentModule appointmentModule;
    @Autowired private AuthModule        authModule;

    // ================================================================
    // HOME  GET /
    // ================================================================
    @GetMapping("/")
    public String home(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String day,
            @RequestParam(required = false) String time,
            HttpSession session,
            Model model) {

        model.addAttribute("tutors",  tutorModule.search(subject, city, day, time));
        model.addAttribute("subject", subject);
        model.addAttribute("city",    city);
        model.addAttribute("day",     day);
        model.addAttribute("time",    time);
        model.addAttribute("userType", session.getAttribute("userType"));

        return "home";
    }

    // ================================================================
    // LOGIN  GET /login
    // ================================================================
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // ================================================================
    // LOGIN  POST /login
    // ================================================================
    @PostMapping("/login")
    public String processLogin(
            @RequestParam String userType,
            @RequestParam String username,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        if (userType.equals("tutor")) {
            Map<String, Object> tutor = tutorModule.findByUsername(username);

            if (tutor == null || !authModule.verifyPassword(password, (String) tutor.get("PasswordHash"))) {
                model.addAttribute("error", "Invalid username or password.");
                return "login";
            }

            session.setAttribute("userId",   tutor.get("TutorID"));
            session.setAttribute("userType", "tutor");
            session.setAttribute("username", username);

        } else {
            Map<String, Object> parent = parentModule.findByUsername(username);

            if (parent == null || !authModule.verifyPassword(password, (String) parent.get("PasswordHash"))) {
                model.addAttribute("error", "Invalid username or password.");
                return "login";
            }

            session.setAttribute("userId",   parent.get("ParentID"));
            session.setAttribute("userType", "parent");
            session.setAttribute("username", username);
        }

        return "redirect:/account";
    }

    // ================================================================
    // LOGOUT  GET /logout
    // ================================================================
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    // ================================================================
    // CREATE ACCOUNT  GET /createAccount
    // ================================================================
    @GetMapping("/createAccount")
    public String createAccount() {
        return "createaccount";
    }

    // ================================================================
    // CREATE ACCOUNT  POST /createAccount
    // ================================================================
    @PostMapping("/createAccount")
    public String processCreateAccount(
            @RequestParam String userType,
            @RequestParam String firstName,
            @RequestParam(required = false, defaultValue = "") String mi,
            @RequestParam String lastName,
            @RequestParam String city,
            @RequestParam(required = false) String rate,
            @RequestParam String username,
            @RequestParam String password,
            Model model) {

        if (userType.equals("tutor")) {
            if (tutorModule.usernameExists(username)) {
                model.addAttribute("error", "Username already taken.");
                return "createaccount";
            }
            double parsedRate = (rate != null && !rate.isEmpty())
                ? Double.parseDouble(rate) : 0.0;
            tutorModule.createTutor(
                firstName, mi, lastName, city, parsedRate,
                username, authModule.hashPassword(password)
            );

        } else {
            if (parentModule.usernameExists(username)) {
                model.addAttribute("error", "Username already taken.");
                return "createaccount";
            }
            parentModule.createParent(
                firstName + " " + lastName, city,
                username, authModule.hashPassword(password)
            );
        }

        return "redirect:/login";
    }

    // ================================================================
    // ACCOUNT  GET /account
    // ================================================================
    @GetMapping("/account")
    public String account(HttpSession session, Model model) {

        Integer userId  = (Integer) session.getAttribute("userId");
        String userType = (String)  session.getAttribute("userType");

        if (userId == null) return "redirect:/login";

        Map<String, Object> user = new HashMap<>();

        if (userType.equals("tutor")) {
            Map<String, Object> tutor = tutorModule.findById(userId);
            user.put("name",     tutor.get("FirstN") + " " + tutor.get("LastN"));
            user.put("city",     tutor.get("City"));
            user.put("rate",     tutor.get("Rate"));
            user.put("userType", "tutor");

            model.addAttribute("pendingAppointments",   appointmentModule.getPendingForTutor(userId));
            model.addAttribute("confirmedAppointments", appointmentModule.getConfirmedForTutor(userId));

        } else {
            Map<String, Object> parent = parentModule.findById(userId);
            user.put("name",     parent.get("Name"));
            user.put("city",     parent.get("City"));
            user.put("userType", "parent");

            model.addAttribute("appointments", appointmentModule.getAllForParent(userId));
        }

        model.addAttribute("user", user);
        return "account";
    }
    // ================================================================
    // ADD SUBJECT POST /account/addSubjects
    // ================================================================
    @PostMapping("/account/subjects")
    public String addSubjects(
            @RequestParam(required = false) List<String> subjects,
            HttpSession session){
        Integer userID = (Integer) session.getAttribute("userId");
        if(userID == null) return "redirect:/login";
        if(subjects != null) {
            tutorModule.updateSubjects(userID, subjects);
        }
        return "redirect:/account";
    }

    // ================================================================
    // APPOINTMENT BROWSE  GET /appointmentBrowse
    // ================================================================
    @GetMapping("/appointmentBrowse")
    public String appointmentBrowse(
            @RequestParam int tutorId,
            @RequestParam(defaultValue = "0") int weekOffset,
            Model model) {

        model.addAttribute("tutor",        tutorModule.findById(tutorId));
        model.addAttribute("subjects",     tutorModule.getSubjects(tutorId));
        model.addAttribute("calendarDays", appointmentModule.buildCalendar(tutorId, weekOffset));
        model.addAttribute("weekLabel",    appointmentModule.buildWeekLabel(weekOffset));
        model.addAttribute("weekOffset",   weekOffset);

        return "appointmentBrowse";
    }

    // ================================================================
    // BOOK APPOINTMENT — POST /appointmentBrowse/book
    // ================================================================
    @PostMapping("/appointmentBrowse/book")
    public String bookAppointment(
            @RequestParam int    tutorId,
            @RequestParam int weekOffSet,
            @RequestParam String day,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @RequestParam(defaultValue = "false") boolean weekly,
            HttpSession session,
            Model model) throws IOException, OverlapException {

        Integer parentId = (Integer) session.getAttribute("userId");
        String  userType = (String)  session.getAttribute("userType");

        if (parentId == null || !"parent".equals(userType)) return "redirect:/login";

        appointmentModule.book(tutorId, parentId, day, weekOffSet, startTime, endTime, weekly);

        model.addAttribute("tutor",       tutorModule.findById(tutorId));
        model.addAttribute("appointment", appointmentModule.getLastBooked(tutorId, parentId));
        model.addAttribute("day",         day);
        model.addAttribute("startTime",   startTime);
        model.addAttribute("endTime",     endTime);
        model.addAttribute("weekly",      weekly);

        return "confirmation";
    }

    // ================================================================
    // ACCEPT APPOINTMENT — POST /appointments/accept (tutor only)
    // ================================================================
    @PostMapping("/appointments/accept")
    public String acceptAppointment(
            @RequestParam int appointmentId,
            HttpSession session) {

        if (!"tutor".equals(session.getAttribute("userType"))) return "redirect:/login";
        appointmentModule.accept(appointmentId);
        return "redirect:/account";
    }

    // ================================================================
    // REJECT APPOINTMENT — POST /appointments/reject (tutor only)
    // ================================================================
    @PostMapping("/appointments/reject")
    public String rejectAppointment(
            @RequestParam int appointmentId,
            HttpSession session) {

        if (!"tutor".equals(session.getAttribute("userType"))) return "redirect:/login";
        appointmentModule.delete(appointmentId);
        return "redirect:/account";
    }

    // ================================================================
    // CANCEL APPOINTMENT — POST /appointments/cancel (parent only)
    // ================================================================
    @PostMapping("/appointments/cancel")
    public String cancelAppointment(
            @RequestParam int appointmentId,
            HttpSession session) {

        if (!"parent".equals(session.getAttribute("userType"))) return "redirect:/login";
        appointmentModule.delete(appointmentId);
        return "redirect:/account";
    }
    @GetMapping("/health")
    public Map health(){
        return appointmentModule.health();
    }
}
