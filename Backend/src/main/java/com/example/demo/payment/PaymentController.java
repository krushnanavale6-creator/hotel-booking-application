
package com.example.demo.payment;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import com.example.demo.Booking.Booking;
import com.example.demo.Booking.BookingRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingRepository bookingRepository;

    public PaymentController(PaymentService paymentService, BookingRepository bookingRepository) {
        this.paymentService = paymentService;
        this.bookingRepository = bookingRepository;
    }

    private boolean belongsToUser(Long bookingId, String email) {
        return bookingRepository.findById(bookingId)
                .map(booking -> booking.getGuestEmail() != null
                        && booking.getGuestEmail().equalsIgnoreCase(email))
                .orElse(false);
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> createPaymentOrder(
            @RequestBody Map<String, Long> request, Authentication authentication) {

        try {
            Long bookingId = request.get("bookingId");

            if (bookingId == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "bookingId is required"));
            }

            if (!belongsToUser(bookingId, authentication.getName())) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> order =
                    paymentService.createOrder(bookingId);

            return ResponseEntity.ok(order);

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (Exception e) {
        	e.printStackTrace(); 
        	
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "error",
                            "Unable to create Razorpay order"
                    ));
        }
    }
    @PostMapping("/verify")
    public ResponseEntity<?> verifyPayment(@RequestBody Map<String, Object> request, Authentication authentication) {
        try {
            Long bookingId = Long.valueOf(request.get("bookingId").toString());

            if (!belongsToUser(bookingId, authentication.getName())) {
                return ResponseEntity.notFound().build();
            }

            String razorpayOrderId =
                    request.get("razorpay_order_id").toString();

            String razorpayPaymentId =
                    request.get("razorpay_payment_id").toString();

            String razorpaySignature =
                    request.get("razorpay_signature").toString();

            paymentService.verifyPayment(
                    bookingId,
                    razorpayOrderId,
                    razorpayPaymentId,
                    razorpaySignature
            );

            return ResponseEntity.ok(
                    Map.of("message", "Payment verified successfully")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Payment verification failed"));
        }
    }
}
