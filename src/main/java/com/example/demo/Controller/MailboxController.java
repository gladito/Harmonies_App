package com.example.demo.Controller;

import com.example.demo.Models.SentEmail;
import com.example.demo.Services.EmailService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class MailboxController {

    private final EmailService emailService;

    public MailboxController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping("/mailbox")
    public String showMailbox(@RequestParam(defaultValue = "") String email,
                              @RequestParam(required = false) Long selected,
                              Model model) {
        List<SentEmail> emails = emailService.listEmails(email);
        SentEmail selectedEmail = null;
        if (selected != null) {
            selectedEmail = emailService.findById(selected).orElse(null);
        }
        if (selectedEmail == null && !emails.isEmpty()) {
            selectedEmail = emails.get(0);
        }

        model.addAttribute("emails", emails);
        model.addAttribute("selectedEmail", selectedEmail);
        model.addAttribute("emailFilter", email == null ? "" : email.trim());
        model.addAttribute("smtpActive", emailService.isSmtpConfigured());
        return "mailbox";
    }
}
