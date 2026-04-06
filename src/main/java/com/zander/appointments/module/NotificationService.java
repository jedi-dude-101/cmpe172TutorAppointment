package com.zander.appointments.module;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.*;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class NotificationService {

    @Value("${sendgrid.api.key}")
    private String sendGridApiKey;

    public void sendConfirmation(String toEmail, String studentName, String dateTime) throws IOException {
        Email from = new Email("zanderprograms@gmail.com", "tutorConnect");
        Email to = new Email(toEmail);
        String subject = "Appointment Confirmed";
        Content content = new Content("text/plain",
                "Hi " + studentName + ", your appointment on " + dateTime + " has been confirmed.");

        Mail mail = new Mail(from, subject, to, content);
        SendGrid sg = new SendGrid(sendGridApiKey);
        Request request = new Request();
        request.setMethod(Method.POST);
        request.setEndpoint("mail/send");
        request.setBody(mail.build());
        System.out.println("Before Mail API Request");
        sg.api(request);
        System.out.println("After Mail API Request");
    }
}
