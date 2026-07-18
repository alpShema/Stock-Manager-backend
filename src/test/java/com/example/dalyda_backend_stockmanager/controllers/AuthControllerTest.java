package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.services.Impl.JwtServiceImpl;
import com.example.dalyda_backend_stockmanager.services.TokenRevocationService;
import com.example.dalyda_backend_stockmanager.services.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Loads only the AuthController bean — no database, no full application context
@WebMvcTest(AuthController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
class AuthControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean UserService userService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    @Test
    @WithMockUser // login is permitAll, but @WebMvcTest still needs an active security context
    void login_withValidCredentials_returns200AndToken() throws Exception {
        UserDto.LoginDto dto = new UserDto.LoginDto();
        dto.setEmail("admin@dalyda.com");
        dto.setPassword("password123");

        given(userService.logIn(any(UserDto.LoginDto.class))).willReturn("mock.jwt.token"); // stub the service to return a fake token

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf()) // MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("mock.jwt.token")); // token is nested under $.data in the response wrapper
    }

    @Test
    @WithMockUser
    void login_withMissingEmail_returns400() throws Exception {
        UserDto.LoginDto dto = new UserDto.LoginDto();
        dto.setPassword("password123"); // email is @NotBlank — omitting it should trigger validation

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest()); // @Valid on the controller parameter rejects the request
    }

    @Test
    @WithMockUser
    void login_withMissingPassword_returns400() throws Exception {
        UserDto.LoginDto dto = new UserDto.LoginDto();
        dto.setEmail("admin@dalyda.com"); // password is @NotBlank — omitting it should trigger validation

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "SUPER_ADMIN") // logout requires an authenticated user
    void logout_whenAuthenticated_returns200() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    // no @WithMockUser — simulates a request with no Authorization header
    void logout_withoutAuth_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").with(csrf()))
                .andExpect(status().isUnauthorized()); // Spring Security rejects unauthenticated access
    }
}
