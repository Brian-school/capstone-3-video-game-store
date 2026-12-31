package org.yearup.controllers;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Profile;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/profile")
@PreAuthorize("isAuthenticated()")
@CrossOrigin
@AllArgsConstructor
public class ProfileController {

    ProfileService profileService;

    UserService userService;

    @GetMapping
    public ResponseEntity<Profile> getUserProfile(Principal principal) {
        String name = principal.getName();
        int userId = userService.getIdByUsername(name);
        try {
            Profile p = profileService.getProfile(userId);
            return ResponseEntity.ok(p);
        } catch (NoSuchElementException e) {
            // profile doesn't exist
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping
    public ResponseEntity<Profile> updateProfile(@RequestBody Profile profile, Principal principal) {
        String name = principal.getName();
        int userId = userService.getIdByUsername(name);
        try {
            Profile updated = profileService.updateProfile(userId, profile);
            return ResponseEntity.ok(updated);
        } catch (NoSuchElementException e) {
            // profile doesn't exist
            return ResponseEntity.notFound().build();
        }
    }
}
