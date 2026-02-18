package com.aura.dropshipping.services;

import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.repositories.OrderRepository;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    @Value("${stripe.api-key}")
    private String stripeApiKey;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    @Value("${stripe.currency}")
    private String currency;

    private final OrderRepository orderRepository;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeApiKey;
    }

    @Transactional
    public PaymentIntent createPaymentIntent(Order order, String paymentMethodId) {
        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(order.getTotalAmount()
                    .multiply(new BigDecimal("100"))
                    .longValue())
                .setCurrency(currency.toLowerCase())
                .setPaymentMethod(paymentMethodId)
                .setConfirmationMethod(PaymentIntentCreateParams.ConfirmationMethod.MANUAL)
                .setConfirm(true)
                .putMetadata("orderId", order.getId())
                .putMetadata("orderNumber", order.getOrderNumber())
                .putMetadata("customerEmail", order.getUserEmail())
                .build();

            PaymentIntent intent = PaymentIntent.create(params);

            log.info("Payment intent created: {} for order: {}", intent.getId(), order.getOrderNumber());

            return intent;

        } catch (StripeException e) {
            log.error("Stripe payment intent creation failed: {}", e.getMessage());
            throw new BadRequestException("Payment processing failed: " + e.getMessage());
        }
    }

    @Transactional
    public Charge processPayment(Order order, String stripeToken) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("amount", order.getTotalAmount()
                .multiply(new BigDecimal("100"))
                .longValue());
            params.put("currency", currency.toLowerCase());
            params.put("description", "Order " + order.getOrderNumber());
            params.put("source", stripeToken);

            Map<String, String> metadata = new HashMap<>();
            metadata.put("orderId", order.getId());
            metadata.put("orderNumber", order.getOrderNumber());
            metadata.put("customerEmail", order.getUserEmail());
            params.put("metadata", metadata);

            Charge charge = Charge.create(params);

            log.info("Payment processed successfully: {} for order: {}",
                charge.getId(), order.getOrderNumber());

            return charge;

        } catch (StripeException e) {
            log.error("Stripe payment failed: {}", e.getMessage());
            throw new BadRequestException("Payment failed: " + e.getMessage());
        }
    }

    @Transactional
    public Refund processRefund(String orderId, BigDecimal amount) {
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

            Map<String, Object> params = new HashMap<>();
            params.put("payment_intent", order.getPaymentId());

            if (amount != null) {
                params.put("amount", amount.multiply(new BigDecimal("100")).longValue());
            }

            Refund refund = Refund.create(params);

            order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
            order.setRefundAmount(amount);
            order.setRefundedAt(LocalDateTime.now());
            orderRepository.save(order);

            log.info("Refund processed: {} for order: {}", refund.getId(), orderId);

            return refund;

        } catch (StripeException e) {
            log.error("Refund failed: {}", e.getMessage());
            throw new BadRequestException("Refund failed: " + e.getMessage());
        }
    }

    public void handleWebhook(String payload, String sigHeader) {
        // Implementation for handling Stripe webhooks
    }
}