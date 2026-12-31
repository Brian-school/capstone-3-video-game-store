package org.yearup.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yearup.controllers.ProfileController;
import org.yearup.models.Profile;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProfileController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class ProfileControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    @MockitoBean
    ProfileService profileService;

    @MockitoBean
    UserService userService;

    private static final int USER_ID = 7;

    // the userId in here belongs to someone else on purpose, the controller should ignore it
    private static final String BODY = """
            {"userId": 99, "firstName": "Joe", "city": "Dallas"}
            """;

    private final Profile profile = new Profile(USER_ID, "Joe", "Joesephus", "800-555-1234",
            "joe@example.com", "789 Oak Avenue", "Dallas", "TX", "75051");

    // the controller looks up the logged in user by name to get their id
    @BeforeEach
    void setUpUser() {
        when(userService.getIdByUsername("joe")).thenReturn(USER_ID);
    }

    @Test
    void getProfileReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(get("/profile"))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(profileService);
    }

    @Test
    void updateProfileReturns401WhenLoggedOut() throws Exception {
        // arrange, act
        mockMvc.perform(put("/profile").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(profileService);
    }

    @Test
    @WithMockUser(username = "joe")
    void getProfileReturnsProfileOfLoggedInUser() throws Exception {
        // arrange
        when(profileService.getProfile(USER_ID)).thenReturn(profile);
        // act
        mockMvc.perform(get("/profile"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.firstName").value("Joe"));
    }

    @Test
    @WithMockUser(username = "joe")
    void getProfileReturns404WhenMissing() throws Exception {
        // arrange
        when(profileService.getProfile(USER_ID)).thenThrow(new NoSuchElementException());
        // act
        mockMvc.perform(get("/profile"))
                // assert
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "joe")
    void updateProfileUsesLoggedInUsersIdInsteadOfTheOneInTheBody() throws Exception {
        // arrange
        when(profileService.updateProfile(eq(USER_ID), any(Profile.class))).thenReturn(profile);
        // act
        mockMvc.perform(put("/profile").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert(s)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(USER_ID));
        verify(profileService).updateProfile(eq(USER_ID), argThat(p -> p.getCity().equals("Dallas")));
    }

    @Test
    @WithMockUser(username = "joe")
    void updateProfileReturns404WhenMissing() throws Exception {
        // arrange
        when(profileService.updateProfile(eq(USER_ID), any(Profile.class))).thenThrow(new NoSuchElementException());
        // act
        mockMvc.perform(put("/profile").contentType(MediaType.APPLICATION_JSON).content(BODY))
                // assert
                .andExpect(status().isNotFound());
    }
}
