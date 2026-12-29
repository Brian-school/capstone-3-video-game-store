package org.yearup.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.yearup.models.Profile;
import org.yearup.repository.ProfileRepository;

import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@AllArgsConstructor
public class ProfileService
{
    private final ProfileRepository profileRepository;

    public Profile create(Profile profile)
    {
        return profileRepository.save(profile);
    }

    public Profile getProfile(int userId) throws NoSuchElementException {
        Optional<Profile> profile = profileRepository.findByUserId(userId);
        return profile.get();
    }

    public Profile updateProfile(int userId, Profile updatedProfile) throws NoSuchElementException {
        Optional<Profile> optionalProfile = profileRepository.findByUserId(userId);
        if (optionalProfile.isEmpty()) {
            throw new NoSuchElementException();
        }
        Profile oldProfile = optionalProfile.get();
        oldProfile.setAddress(updatedProfile.getAddress());
        oldProfile.setCity(updatedProfile.getCity());
        oldProfile.setState(updatedProfile.getState());
        oldProfile.setZip(updatedProfile.getZip());
        oldProfile.setEmail(updatedProfile.getEmail());
        oldProfile.setFirstName(updatedProfile.getFirstName());
        oldProfile.setLastName(updatedProfile.getLastName());
        oldProfile.setPhone(updatedProfile.getPhone());

        return profileRepository.save(oldProfile);
    }
}
