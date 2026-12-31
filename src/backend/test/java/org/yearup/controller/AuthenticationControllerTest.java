package org.yearup.controller;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yearup.controllers.AuthenticationController;
import org.yearup.models.User;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthenticationController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class AuthenticationControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TokenProvider tokenProvider; // needed by WebSecurityConfig

    @MockitoBean
    AuthenticationManager authenticationManager; // replaces the real one, so no real passwords are checked

    @MockitoBean
    UserService userService;

    @MockitoBean
    ProfileService profileService;

    private static final String LOGIN_BODY = """
            {"username": "joe", "password": "secret"}
            """;

    private final User user = new User(7, "joe", "hashed", "ROLE_USER");

    private static String registerBody(String username, String password, String confirmPassword) {
        return """
                {"username": "%s", "password": "%s", "confirmPassword": "%s", "role": "USER"}
                """.formatted(username, password, confirmPassword);
    }

    @Test
    void loginReturnsTokenInBodyAndHeader() throws Exception {
        // arrange
        Authentication authentication = new UsernamePasswordAuthenticationToken("joe", null, List.of());
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(tokenProvider.createToken(authentication, false)).thenReturn("fake-token");
        when(userService.getByUserName("joe")).thenReturn(user);
        // act
        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                // assert
                .andExpect(status().isOk())
                .andExpect(header().string("Authorization", "Bearer fake-token"))
                .andExpect(jsonPath("$.token").value("fake-token"))
                .andExpect(jsonPath("$.user.username").value("joe"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void loginReturns401WhenPasswordIsWrong() throws Exception {
        // arrange
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));
        // act
        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                // assert(s)
                .andExpect(status().isUnauthorized());
        verify(tokenProvider, never()).createToken(any(), anyBoolean());
    }

    @Test
    void registerReturns201AndHidesPassword() throws Exception {
        // arrange
        when(userService.create(any(User.class))).thenReturn(user);
        // act
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("joe", "secret", "secret")))
                // assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("joe"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registerCreatesProfileWithNewUsersId() throws Exception {
        // arrange
        when(userService.create(any(User.class))).thenReturn(user);
        // act
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("joe", "secret", "secret")))
                // assert(s)
                .andExpect(status().isCreated());
        verify(profileService).create(argThat(profile -> profile.getUserId() == 7));
    }

    @Test
    void registerReturns400WhenUsernameIsTaken() throws Exception {
        // arrange
        when(userService.exists("joe")).thenReturn(true);
        // act
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("joe", "secret", "secret")))
                // assert(s)
                .andExpect(status().isBadRequest());
        verify(userService, never()).create(any());
        verifyNoInteractions(profileService);
    }

    @Test
    void registerReturns400WhenUsernameIsBlank() throws Exception {
        // arrange, act
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("", "secret", "secret")))
                // assert(s)
                .andExpect(status().isBadRequest());
        verify(userService, never()).create(any());
        verifyNoInteractions(profileService);
    }
}
