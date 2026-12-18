package com.example.demo.Models;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "sent_emails")
public class SentEmail extends BaseEntity {

    @Column(name = "recipient_email", nullable = false, length = 255)
    private String recipientEmail;

    @Column(name = "recipient_username", length = 80)
    private String recipientUsername;

    @Column(name = "email_type", nullable = false, length = 32)
    private String emailType;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(name = "html_body", nullable = false, length = 6000)
    private String htmlBody;

    @Column(name = "action_url", length = 500)
    private String actionUrl;

    @Column(name = "action_label", length = 80)
    private String actionLabel;

    @Column(name = "delivery_status", nullable = false, length = 32)
    private String deliveryStatus;

    public SentEmail() {
    }

    public SentEmail(String recipientEmail,
                     String recipientUsername,
                     String emailType,
                     String subject,
                     String htmlBody,
                     String actionUrl,
                     String actionLabel,
                     String deliveryStatus) {
        this.recipientEmail = Objects.requireNonNull(recipientEmail);
        this.recipientUsername = recipientUsername;
        this.emailType = Objects.requireNonNull(emailType);
        this.subject = Objects.requireNonNull(subject);
        this.htmlBody = Objects.requireNonNull(htmlBody);
        this.actionUrl = actionUrl;
        this.actionLabel = actionLabel;
        this.deliveryStatus = Objects.requireNonNull(deliveryStatus);
    }

    public void setDeliveryStatus(String deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getRecipientUsername() {
        return recipientUsername;
    }

    public String getEmailType() {
        return emailType;
    }

    public String getSubject() {
        return subject;
    }

    public String getHtmlBody() {
        return htmlBody;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public String getDeliveryStatus() {
        return deliveryStatus;
    }
}
