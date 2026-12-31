package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.yearup.models.User;
import org.yearup.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @InjectMocks
    UserService userService;

    @Mock
    UserRepository userRepository;

    private final User user = new User(7, "joe", "hashed", "ROLE_USER");

    @Test
    void getAllReturnsEveryUser() {
        // arrange
        when(userRepository.findAll()).thenReturn(List.of(user));
        // act
        List<User> actual = userService.getAll();
        // assert
        assertEquals(List.of(user), actual);
    }

    @Test
    void getUserByIdReturnsUser() {
        // arrange
        when(userRepository.findById(7)).thenReturn(Optional.of(user));
        // act + assert
        assertEquals(user, userService.getUserById(7));
    }

    @Test
    void getUserByIdReturnsNullWhenMissing() {
        // arrange
        when(userRepository.findById(999)).thenReturn(Optional.empty());
        // act + assert
        assertNull(userService.getUserById(999));
    }

    @Test
    void getByUserNameReturnsUser() {
        // arrange
        when(userRepository.findByUsername("joe")).thenReturn(user);
        // act + assert
        assertEquals(user, userService.getByUserName("joe"));
    }

    @Test
    void getIdByUsernameReturnsId() {
        // arrange
        when(userRepository.findByUsername("joe")).thenReturn(user);
        // act + assert
        assertEquals(7, userService.getIdByUsername("joe"));
    }

    @Test
    void getIdByUsernameReturnsNegativeOneWhenMissing() {
        // arrange
        when(userRepository.findByUsername("nobody")).thenReturn(null);
        // act + assert
        assertEquals(-1, userService.getIdByUsername("nobody"));
    }

    @Test
    void existsReturnsWhetherUsernameIsTaken() {
        // arrange
        when(userRepository.existsByUsername("joe")).thenReturn(true);
        when(userRepository.existsByUsername("nobody")).thenReturn(false);
        // act + assert
        assertTrue(userService.exists("joe"));
        assertFalse(userService.exists("nobody"));
    }

    @Test
    void createHashesPasswordBeforeSaving() {
        // arrange
        User newUser = new User(0, "jane", "secret", "ROLE_USER");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        // act
        User actual = userService.create(newUser);
        // assert
        assertNotEquals("secret", actual.getPassword());
        // hashes are different every time, so check that the original password matches the hash
        assertTrue(new BCryptPasswordEncoder().matches("secret", actual.getPassword()));
        assertEquals("jane", actual.getUsername());
    }
}
