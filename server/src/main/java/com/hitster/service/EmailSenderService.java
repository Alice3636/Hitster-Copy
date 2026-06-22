package com.hitster.service;

import com.hitster.controller.EmailDeliveryException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * Service responsible for dispatching outbound emails (like password reset
 * codes).
 * This class uses a hybrid design pattern: it is a Spring-managed bean to get
 * the JavaMailSender injected, but it exposes a static method so it can be
 * called globally without needing to inject this service everywhere.
 */
@Service
public class EmailSenderService {

    private static final Logger log = LoggerFactory.getLogger(EmailSenderService.class);
    private static final String FROM_ADDRESS = "hitster@test-eqvygm0y06jl0p7w.mlsender.net";

    private static EmailSenderService instance;

    private final JavaMailSender mailSender;

    @Autowired
    public EmailSenderService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Lifecycle hook executed by Spring immediately after this bean is created.
     * This bridges the gap between Spring's dependency injection and our static
     * method
     * by saving the initialized bean into the static 'instance' variable.
     */
    @PostConstruct
    public void init() {
        EmailSenderService.instance = this;
    }

    /**
     * Dispatches a plain-text email to the specified recipient.
     * 
     * @param to      The recipient's email address
     * @param subject The subject line of the email
     * @param text    The main body content of the email
     * @throws EmailDeliveryException If the service isn't ready or the mail server
     *                                rejects the payload,
     *                                allowing the upstream controller to handle the
     *                                failure gracefully.
     */
    public static void sendEmail(String to, String subject, String text) {
        if (instance == null) {
            log.error("EmailSenderService is not initialized yet!");
            throw new EmailDeliveryException("Email service is not available.");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(FROM_ADDRESS);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        try {
            instance.mailSender.send(message);
            log.info("Email successfully sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage(), e);
            throw new EmailDeliveryException("Failed to send the verification email.", e);
        }
    }
}