package com.aura.dropshipping.services;

import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.models.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // ==============================
    // USER AUTH EMAILS
    // ==============================

    @Async
    public void sendVerificationEmail(String to, String token) {
        try {
            Context context = new Context();
            context.setVariable("verificationLink",
                    "http://localhost:3000/verify-email?token=" + token);

            String htmlContent = templateEngine.process("email/verification", context);

            sendEmail(to, "Verify Your Email - Aura Dropshipping", htmlContent);
            log.info("Verification email sent to: {}", to);

        } catch (Exception e) {
            log.error("Failed to send verification email to {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendPasswordResetEmail(String to, String token) {
        try {
            Context context = new Context();
            context.setVariable("resetLink",
                    "http://localhost:3000/reset-password?token=" + token);

            String htmlContent = templateEngine.process("email/password-reset", context);

            sendEmail(to, "Reset Your Password - Aura Dropshipping", htmlContent);
            log.info("Password reset email sent to: {}", to);

        } catch (Exception e) {
            log.error("Failed to send password reset email to {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendWelcomeEmail(String to, String name) {
        try {
            Context context = new Context();
            context.setVariable("name", name);

            String htmlContent = templateEngine.process("email/welcome", context);

            sendEmail(to, "Welcome to Aura Dropshipping!", htmlContent);
            log.info("Welcome email sent to: {}", to);

        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", to, e.getMessage());
        }
    }

    // ==============================
    // ORDER EMAILS
    // ==============================

    @Async
    public void sendOrderConfirmation(Order order) {
        try {
            Context context = new Context();
            context.setVariable("order", order);
            context.setVariable("orderUrl",
                    "http://localhost:3000/orders/" + order.getOrderNumber());

            String htmlContent = templateEngine.process("email/order-confirmation", context);

            sendEmail(order.getUserEmail(),
                    "Order Confirmation #" + order.getOrderNumber() + " - Aura Dropshipping",
                    htmlContent);

            log.info("Order confirmation email sent to: {}", order.getUserEmail());

        } catch (Exception e) {
            log.error("Failed to send order confirmation email: {}", e.getMessage());
        }
    }

    @Async
    public void sendOrderStatusUpdate(Order order) {
        try {
            Context context = new Context();
            context.setVariable("order", order);
            context.setVariable("trackingUrl",
                    order.getTrackingNumber() != null
                            ? "https://www.carrier.com/track?number=" + order.getTrackingNumber()
                            : null);

            String htmlContent = templateEngine.process("email/order-status-update", context);

            sendEmail(order.getUserEmail(),
                    "Order Status Update #" + order.getOrderNumber() + " - Aura Dropshipping",
                    htmlContent);

            log.info("Order status update email sent to: {}", order.getUserEmail());

        } catch (Exception e) {
            log.error("Failed to send order status update email: {}", e.getMessage());
        }
    }

    // ==============================
    // ADMIN EMAILS
    // ==============================

    @Async
    public void sendLowStockAlert(Product product) {
        try {
            Context context = new Context();
            context.setVariable("product", product);
            context.setVariable("adminUrl", "http://localhost:3000/admin/inventory");

            String htmlContent = templateEngine.process("email/low-stock-alert", context);

            sendEmail("admin@auradropshipping.com",
                    "Low Stock Alert: " + product.getName(),
                    htmlContent);

            log.info("Low stock alert email sent for product: {}", product.getSku());

        } catch (Exception e) {
            log.error("Failed to send low stock alert email: {}", e.getMessage());
        }
    }

    // ==============================
    // BULK EMAIL
    // ==============================

    @Async
    public void sendBulkEmail(String to, String subject, String content) {
        try {
            sendEmail(to, subject, content);
            log.info("Bulk email sent to: {}", to);
        } catch (Exception e) {
            // Do not throw exception in bulk process
            log.error("Failed to send bulk email to {}: {}", to, e.getMessage());
        }
    }

    // ==============================
    // CORE EMAIL SENDER
    // ==============================

    private void sendEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);

        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email: " + e.getMessage());
        }
    }
}
