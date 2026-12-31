package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.Profile;
import org.yearup.repository.ProfileRepository;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProfileServiceTest {

    @InjectMocks
    ProfileService profileService;

    @Mock
    ProfileRepository profileRepository;

    private Profile oldProfile() {
        return new Profile(1, "John", "Doe", "999-999-9999", "john@example.com",
                "1234 Normal Ave", "Normington", "TX", "00001");
    }

    @Test
    void createSavesProfile() {
        // arrange
        Profile profile = oldProfile();
        when(profileRepository.save(profile)).thenReturn(profile);
        // act
        Profile actual = profileService.create(profile);
        // assert
        assertEquals(profile, actual);
        verify(profileRepository).save(profile);
    }

    @Test
    void getProfileReturnsProfileOfUser() {
        // arrange
        Profile profile = oldProfile();
        when(profileRepository.findByUserId(1)).thenReturn(Optional.of(profile));
        // act
        Profile actual = profileService.getProfile(1);
        // assert
        assertEquals(profile, actual);
    }

    @Test
    void getProfileThrowsWhenMissing() {
        // arrange
        when(profileRepository.findByUserId(999)).thenReturn(Optional.empty());
        // act + assert
        assertThrows(NoSuchElementException.class, () -> profileService.getProfile(999));
    }

    @Test
    void updateProfileChangesEveryFieldExceptUserId() {
        // arrange
        // this has someone else's userId on purpose, it should be ignored
        Profile changes = new Profile(99, "Jane", "Smith", "111-111-1111", "jane@example.com",
                "5678 Other St", "Elsewhere", "CA", "99999");
        when(profileRepository.findByUserId(1)).thenReturn(Optional.of(oldProfile()));
        when(profileRepository.save(any(Profile.class))).thenAnswer(i -> i.getArgument(0));
        // act
        Profile actual = profileService.updateProfile(1, changes);
        // assert
        assertEquals(1, actual.getUserId());
        assertEquals(changes.getFirstName(), actual.getFirstName());
        assertEquals(changes.getLastName(), actual.getLastName());
        assertEquals(changes.getPhone(), actual.getPhone());
        assertEquals(changes.getEmail(), actual.getEmail());
        assertEquals(changes.getAddress(), actual.getAddress());
        assertEquals(changes.getCity(), actual.getCity());
        assertEquals(changes.getState(), actual.getState());
        assertEquals(changes.getZip(), actual.getZip());
    }

    @Test
    void updateProfileThrowsWhenMissing() {
        // arrange
        when(profileRepository.findByUserId(999)).thenReturn(Optional.empty());
        // act + assert
        assertThrows(NoSuchElementException.class, () -> profileService.updateProfile(999, oldProfile()));
        verify(profileRepository, never()).save(any());
    }
}
