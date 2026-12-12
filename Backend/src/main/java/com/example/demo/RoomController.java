package com.example.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.services.s3.S3ServiceClientConfiguration;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api")


//@CrossOrigin(origins = "http://localhost:5173")

		

public class RoomController {

	private final S3service s3Service;
	private final RoomService roomService;
    private final RoomRepo roomRepo;
    private final HotelRepo hotelRepo;
	
	
	public RoomController(RoomService roomService, S3service s3Service, RoomRepo roomRepo, HotelRepo hotelRepo) {
        this.roomService = roomService;
        this.s3Service = s3Service;
        this.roomRepo = roomRepo;
        this.hotelRepo = hotelRepo;
    }

    private void assertHotelOwner(Long hotelId, String email) {
        Hotel hotel = hotelRepo.findById(hotelId)
                .orElseThrow(() -> new IllegalArgumentException("Hotel not found"));
        if (hotel.getOwnerEmail() == null || !hotel.getOwnerEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("You can only manage rooms for your own hotel");
        }
    }

    private void requireOwnedRoom(Long roomId, String email) {
        Room room = roomRepo.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room not found"));
        if (room.getHotel() == null) throw new AccessDeniedException("Room has no hotel owner");
        assertHotelOwner(room.getHotel().getId(), email);
    }
	
	@GetMapping("/rooms")
	public List<Room> getALlRooms(){
		return roomService.getAllRooms();
		
	}
	@GetMapping("/rooms/{id}")
	public ResponseEntity<Room> getRoomById(@PathVariable Long id) {
		return roomService.getRoomById(id)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}
	@GetMapping("/rooms/owner/{email}")
    @PreAuthorize("hasRole('OWNER')")
	public List<Room> getRoomsByOwner(@PathVariable String email, Authentication authentication) {
        return roomService.getRoomByOwner(authentication.getName());
    }
	
	@PostMapping("/rooms")
    @PreAuthorize("hasRole('OWNER')")
    public Room saveRoom(@RequestBody Room room, Authentication authentication) {
        if (room.getHotel() == null || room.getHotel().getId() == null) {
            throw new IllegalArgumentException("Hotel is required");
        }
        assertHotelOwner(room.getHotel().getId(), authentication.getName());
        return roomService.saveRoom(room);
    }
	
	@PatchMapping("/rooms/{id}/availability")
    @PreAuthorize("hasRole('OWNER')")
    public Room updateAvailability(@PathVariable Long id, @RequestBody Map<String, Boolean> body, Authentication authentication) {
        requireOwnedRoom(id, authentication.getName());
        return roomService.updateAvailability(id, Boolean.TRUE.equals(body.get("available")));
    }
	
	@PostMapping(value = "/rooms/with-images", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('OWNER')")
    public Room saveRoomWithImages(
            @RequestPart("room") Room room,
            @RequestPart(value = "images", required = false) List<MultipartFile> images,
            Authentication authentication) {

        if (room.getHotel() == null || room.getHotel().getId() == null) {
            throw new IllegalArgumentException("Hotel is required");
        }
        assertHotelOwner(room.getHotel().getId(), authentication.getName());
        if (images != null) {
	        List<String> imageUrls = new ArrayList<>();
	        for (MultipartFile image : images) {
	            String url = s3Service.uploadFile(image);
	            imageUrls.add(url);
	        }
	        room.setImages(imageUrls);
	    }

	    return roomService.saveRoom(room);
	}
	@PutMapping(value = "/rooms/{id}", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('OWNER')")
    public Room updateRoom(
            @PathVariable Long id,
            @RequestPart("room") Room room,
            @RequestPart(value = "images", required = false) List<MultipartFile> images,
            Authentication authentication) {
        requireOwnedRoom(id, authentication.getName());
        List<String> imageUrls = null;
		
		if (images != null && !images.isEmpty()) {
			imageUrls = new ArrayList<>();
			for (MultipartFile image : images) {
				imageUrls.add(s3Service.uploadFile(image));
			}
		}
		
		return roomService.updateRoom(id, room, imageUrls);
	}
}
