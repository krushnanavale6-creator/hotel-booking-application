package com.example.demo.Booking;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.example.demo.auth.AppUser;
import com.example.demo.auth.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookingService;
    private final AppUserRepository users;

    public BookingController(BookingService bookingService, AppUserRepository users) {
        this.bookingService = bookingService;
        this.users = users;
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<Booking> getBookingById(@PathVariable Long id, Authentication authentication) {
        return bookingService.getBookingById(id)
                .filter(booking -> booking.getGuestEmail() != null
                        && booking.getGuestEmail().equalsIgnoreCase(authentication.getName()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Keep the existing URL shape temporarily for frontend migration, but never trust its email parameter.
    @GetMapping("/bookings/user/{email}")
    public List<Booking> getBookingsByEmail(@PathVariable String email, Authentication authentication) {
        return bookingService.getBookingByEmail(authentication.getName());
    }

    @GetMapping("/bookings/owner/{email}")
    @PreAuthorize("hasRole('OWNER')")
    public List<Booking> getBookingsByOwner(@PathVariable String email, Authentication authentication) {
        return bookingService.getBookingsByOwner(authentication.getName());
    }

    @GetMapping("/bookings/check-availability")
    public ResponseEntity<Map<String, Boolean>> checkAvailability(
            @RequestParam Long roomId,
            @RequestParam String checkIn,
            @RequestParam String checkOut) {
        boolean available = bookingService.isRoomAvailable(
                roomId, LocalDate.parse(checkIn), LocalDate.parse(checkOut));
        return ResponseEntity.ok(Map.of("available", available));
    }

    @PostMapping("/bookings")
    public ResponseEntity<?> saveBooking(@RequestBody Booking booking, Authentication authentication) {
        AppUser user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        // Identity comes from the verified token, not client-controlled guestName/guestEmail fields.
        booking.setGuestEmail(user.getEmail());
        booking.setGuestName(user.getName());
        booking.setId(null);
        booking.setPaymentStatus("UNPAID");
        booking.setStatus("PENDING");
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.saveBooking(booking));
    }
}
