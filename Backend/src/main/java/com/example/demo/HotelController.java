package com.example.demo;

import java.util.List;

import com.example.demo.auth.AppUser;
import com.example.demo.auth.AppUserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hotels")
public class HotelController {
    private final HotelService hotelService;
    private final AppUserRepository users;

    public HotelController(HotelService hotelService, AppUserRepository users) {
        this.hotelService = hotelService;
        this.users = users;
    }

    @GetMapping
    public List<Hotel> getAllHotels() {
        return hotelService.getAllHotels();
    }

    // Preserve the old URL shape during frontend migration, but use the authenticated identity.
    @GetMapping("/owner/{email}")
    @PreAuthorize("hasRole('OWNER')")
    public List<Hotel> getHotelsByOwner(@PathVariable String email, Authentication authentication) {
        return hotelService.getHotelsByOwner(authentication.getName());
    }

    @PostMapping
    public Hotel saveHotel(@RequestBody Hotel hotel, Authentication authentication) {
        AppUser user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        // Never accept an owner identity supplied by the browser.
        hotel.setOwnerEmail(user.getEmail());
        Hotel savedHotel = hotelService.saveHotel(hotel);

        // A user becomes an owner by registering a hotel while authenticated.
        user.setRole("OWNER");
        users.save(user);
        return savedHotel;
    }
}
