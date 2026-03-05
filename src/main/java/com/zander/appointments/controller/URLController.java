package com.zander.appointments.controller;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
@Controller
public class URLController {

    @GetMapping("/")
    public String home(){
        return "Home";
    }

}
