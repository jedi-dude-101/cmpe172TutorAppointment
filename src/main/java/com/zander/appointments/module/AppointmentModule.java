package com.zander.appointments.module;

import com.zander.appointments.exception.BookingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cglib.core.Local;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AppointmentModule — Table Module pattern
 * Handles all business logic and queries for the Appointment table.
 * Also handles calendar building logic for the appointmentBrowse page.
 */
@Component
public class AppointmentModule {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TutorModule tutorModule;
    @Autowired
    private NotificationService notificationService;

    private static final Logger log = LoggerFactory.getLogger(AppointmentModule.class);
    private static final AtomicInteger bookingCount = new AtomicInteger(0);
    private static final AtomicInteger failedBookingCount = new AtomicInteger(0);
    private static final AtomicInteger avgLatencyMs = new AtomicInteger(0);


    // ----------------------------------------------------------------
    // Get all pending appointments for a tutor (Accepted = false)
    // Joins Parent table to include parentName
    // ----------------------------------------------------------------
    public List<Map<String, Object>> getPendingForTutor(int tutorId) {
        return jdbcTemplate.queryForList(
            """
            SELECT a.*, p.Name AS parentName
            FROM Appointment a
            JOIN Parent p ON a.ParentID = p.ParentID
            WHERE a.TutorID = ? AND a.Accepted = false
            ORDER BY a.Year, a.Month, a.Day, a.Time
            """, tutorId
        );
    }

    // ----------------------------------------------------------------
    // Get all confirmed appointments for a tutor (Accepted = true)
    // Joins Parent table to include parentName
    // ----------------------------------------------------------------
    public List<Map<String, Object>> getConfirmedForTutor(int tutorId) {
        return jdbcTemplate.queryForList(
            """
            SELECT a.*, p.Name AS parentName
            FROM Appointment a
            JOIN Parent p ON a.ParentID = p.ParentID
            WHERE a.TutorID = ? AND a.Accepted = true
            ORDER BY a.Year, a.Month, a.Day, a.Time
            """, tutorId
        );
    }

    // ----------------------------------------------------------------
    // Get all appointments for a parent
    // Joins Tutor table to include tutorName
    // ----------------------------------------------------------------
    public List<Map<String, Object>> getAllForParent(int parentId) {
        return jdbcTemplate.queryForList(
            """
            SELECT a.*,
                   CONCAT(t.FirstN, ' ', t.LastN) AS tutorName
            FROM Appointment a
            JOIN Tutor t ON a.TutorID = t.TutorID
            WHERE a.ParentID = ?
            ORDER BY a.Year, a.Month, a.Day, a.Time
            """, parentId
        );
    }

    // ----------------------------------------------------------------
    // Insert a new appointment
    // ----------------------------------------------------------------
    public void book(int tutorId, int parentId, String day,
                     String startTime, String endTime, boolean weekly) throws IOException {

        LocalDate date = LocalDate.now()
            .with(DayOfWeek.valueOf(day.toUpperCase()));

        // If that day already passed this week, move to next week
        if (date.isBefore(LocalDate.now())) {
            date = date.plusWeeks(1);
        }
        System.out.println(startTime);
        System.out.println(endTime);

        LocalTime start = LocalTime.parse(startTime);
        LocalTime end = LocalTime.parse(endTime);
        Duration duration = Duration.between(start, end);
        BigDecimal rate       = (BigDecimal) tutorModule.findById(tutorId).get("Rate");
        BigDecimal timeLengthDecimal = BigDecimal.valueOf(duration.toMinutes()).divide(BigDecimal.valueOf(60));
        BigDecimal cost       = timeLengthDecimal.multiply(rate);
        try {
            jdbcTemplate.update(
                    """
            
                            INSERT INTO Appointment
            (TutorID, ParentID, Year, Month, Day, Time, TimeLength, Price, Accepted, weekly)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, false, ?)
            """,
            tutorId,
            parentId,
            date.getYear(),
            date.getMonthValue(),
            date.getDayOfMonth(),
            startTime,
            timeLengthDecimal,
            cost,
            weekly
        );
        bookingCount.incrementAndGet();
        log.info("Appointment booked: parentId={},tutorId={}", parentId, tutorId);
        }
        catch (DataAccessException e){
            failedBookingCount.incrementAndGet();
            log.error("DB error booking appointment: parentID={},tutorID={}",parentId,tutorId,e);
            throw new BookingException("Unable to complete booking. Please try again");
        }
        notificationService.sendConfirmation("zander.gay@sjsu.edu", "zander", date.toString());
    }

    // ----------------------------------------------------------------
    // Fetch the most recently inserted appointment for a tutor+parent
    // Used to pass data to the confirmation page after booking
    // ----------------------------------------------------------------
    public Map<String, Object> getLastBooked(int tutorId, int parentId) {
        return jdbcTemplate.queryForMap(
            """
            SELECT * FROM Appointment
            WHERE TutorID = ? AND ParentID = ?
            ORDER BY AppointmentID DESC LIMIT 1
            """,
            tutorId, parentId
        );
    }

    // ----------------------------------------------------------------
    // Accept an appointment (set Accepted = true)
    // ----------------------------------------------------------------
    public void accept(int appointmentId) {
        jdbcTemplate.update(
            "UPDATE Appointment SET Accepted = true WHERE AppointmentID = ?",
            appointmentId
        );
    }

    // ----------------------------------------------------------------
    // Reject or cancel an appointment (delete the row)
    // ----------------------------------------------------------------
    public void delete(int appointmentId) {
        jdbcTemplate.update(
            "DELETE FROM Appointment WHERE AppointmentID = ?",
            appointmentId
        );
    }

    // ----------------------------------------------------------------
    // Build the weekly calendar data structure for appointmentBrowse
    // Returns a list of 7 day maps, each with openSlots and busySlots
    // ----------------------------------------------------------------
    public List<Map<String, Object>> buildCalendar(int tutorId, int weekOffset) {

        // Get tutor's availability (open slots)
        List<Map<String, Object>> availability = jdbcTemplate.queryForList(
            "SELECT * FROM Availability WHERE TutorID = ?", tutorId
        );

        // Get tutor's accepted appointments (busy slots)
        List<Map<String, Object>> busyAppointments = jdbcTemplate.queryForList(
            "SELECT * FROM Appointment WHERE TutorID = ? AND Accepted = true", tutorId
        );

        String[] dayNames = {"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
        List<Map<String, Object>> calendarDays = new ArrayList<>();

        for (String dayName : dayNames) {
            Map<String, Object> dayMap = new HashMap<>();

            // Open slots — availability entries matching this day
            List<Map<String, Object>> openSlots = new ArrayList<>();
            for (Map<String, Object> avail : availability) {
                if (dayName.equals(avail.get("Day"))) {
                    openSlots.add(avail);
                }
            }

            // Busy slots — accepted appointments matching this day of week
            List<Map<String, Object>> busySlots = new ArrayList<>();
            for (Map<String, Object> appt : busyAppointments) {
                LocalDate apptDate = LocalDate.of(
                    ((Number) appt.get("Year")).intValue(),
                    ((Number) appt.get("Month")).intValue(),
                    ((Number) appt.get("Day")).intValue()
                );
                if (apptDate.getDayOfWeek().name().equalsIgnoreCase(dayName)) {
                    Map<String, Object> slot = new HashMap<>();
                    slot.put("StartTime", appt.get("Time"));
                    slot.put("EndTime",   appt.get("Time"));
                    busySlots.add(slot);
                }
            }

            dayMap.put("dayName",   dayName);
            dayMap.put("openSlots", openSlots);
            dayMap.put("busySlots", busySlots);
            calendarDays.add(dayMap);
        }

        return calendarDays;
    }

    // ----------------------------------------------------------------
    // Build the week label string e.g. "MARCH 3 to MARCH 9 2026"
    // ----------------------------------------------------------------
    public String buildWeekLabel(int weekOffset) {
        LocalDate monday = LocalDate.now()
            .with(DayOfWeek.MONDAY)
            .plusWeeks(weekOffset);
        LocalDate sunday = monday.plusDays(6);
        return monday.getMonth() + " " + monday.getDayOfMonth()
            + " to " + sunday.getMonth() + " " + sunday.getDayOfMonth()
            + " " + sunday.getYear();
    }

    public Map health(){
        Map status = new HashMap<String,String>();
        try{
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            status.put("database","UP");
        } catch (Exception e){
            status.put("database","DOWN");
            log.error("Health check: DB unreachable",e);
        }
        status.put("Status", "UP");
        status.put("bookingsThisSession", bookingCount);
        status.put("failedBookings", failedBookingCount);
        status.put("avgBookingLatencyMs", avgLatencyMs);
        return status;
    }
}

