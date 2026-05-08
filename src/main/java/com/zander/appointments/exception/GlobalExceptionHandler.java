package com.zander.appointments.exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(OverlapException.class)
    public RedirectView handleOverlap(OverlapException e, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", e.getMessage());// "Time slot conflicts"
        return new RedirectView("/appointmentBrowse?tutorId=" + e.getTutorID()); // your Thymeleaf error template
    }

    @ExceptionHandler(BookingException.class)
    public String handleBooking(BookingException e, Model model) {
        model.addAttribute("error", e.getMessage());
        return "error";
    }
}
