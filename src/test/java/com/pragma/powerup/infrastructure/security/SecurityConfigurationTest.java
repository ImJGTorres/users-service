package com.pragma.powerup.infrastructure.security;

import com.pragma.powerup.application.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.application.dto.response.UserRoleResponseDto;
import com.pragma.powerup.application.handler.IAuthHandler;
import com.pragma.powerup.application.handler.IUserHandler;
import com.pragma.powerup.domain.model.RoleModel;
import com.pragma.powerup.domain.model.UserModel;
import com.pragma.powerup.infrastructure.input.rest.AuthRestController;
import com.pragma.powerup.infrastructure.input.rest.UserRestController;
import com.pragma.powerup.infrastructure.out.security.JwtAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {UserRestController.class, AuthRestController.class})
@Import({SecurityConfiguration.class, SecurityConfigurationTest.JwtTestConfiguration.class})
class SecurityConfigurationTest {
    private static final String OWNERS_URL = "/api/v1/owners";
    private static final String EMPLOYEES_URL = "/api/v1/employees";
    private static final String CLIENTS_URL = "/api/v1/clients";
    private static final String USER_URL = "/api/v1/users/1";
    private static final String CLIENT_PHONE_URL = "/api/v1/clients/21/phone";
    private static final String LOGIN_URL = "/api/v1/auth/login";
    private static final String AUTHORIZATION = "Authorization";

    @TestConfiguration
    static class JwtTestConfiguration {
        @Bean
        JwtAdapter jwtAdapter() {
            String secret = Base64.getEncoder().encodeToString(
                    "unit-test-secret-key-with-more-than-32-bytes".getBytes(StandardCharsets.UTF_8));
            return new JwtAdapter(secret, 60);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAdapter jwtAdapter;

    @MockitoBean
    private IUserHandler userHandler;

    @MockitoBean
    private IAuthHandler authHandler;

    private String bearerTokenFor(String roleName) {
        RoleModel role = new RoleModel();
        role.setName(roleName);
        UserModel user = new UserModel();
        user.setId(1L);
        user.setEmail("user@correo.com");
        user.setRole(role);
        return "Bearer " + jwtAdapter.generateToken(user);
    }

    @Test
    void postOwnersWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required: send a valid token"));
    }

    @Test
    void postOwnersWithOwnerTokenReturns403() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .header(AUTHORIZATION, bearerTokenFor("OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to perform this action"));
    }

    @Test
    void postOwnersWithAdminTokenPassesSecurityAndReachesTheValidation() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .header(AUTHORIZATION, bearerTokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postEmployeesWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required: send a valid token"));
    }

    @Test
    void postEmployeesWithAdminTokenReturns403() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .header(AUTHORIZATION, bearerTokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to perform this action"));
    }

    @Test
    void postEmployeesWithEmployeeTokenReturns403() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .header(AUTHORIZATION, bearerTokenFor("EMPLOYEE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postEmployeesWithOwnerTokenPassesSecurityAndReachesTheValidation() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .header(AUTHORIZATION, bearerTokenFor("OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postClientsWithoutTokenIsPublicAndReachesTheValidation() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postClientsWithAnInvalidTokenIsStillPublicAndDoesNotReturn401() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .header(AUTHORIZATION, "Bearer not-a-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postClientsWithAnyValidTokenReachesTheValidation() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .header(AUTHORIZATION, bearerTokenFor("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postOwnersWithClientTokenReturns403() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .header(AUTHORIZATION, bearerTokenFor("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postEmployeesWithClientTokenReturns403() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .header(AUTHORIZATION, bearerTokenFor("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUserByIdWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get(USER_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getUserByIdWithAnyValidTokenReturns200() throws Exception {
        UserRoleResponseDto response = new UserRoleResponseDto();
        response.setId(1L);
        response.setRole("OWNER");
        when(userHandler.getUserById(1L)).thenReturn(response);

        mockMvc.perform(get(USER_URL).header(AUTHORIZATION, bearerTokenFor("OWNER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void getUserByIdWithAnInvalidTokenReturns401() throws Exception {
        mockMvc.perform(get(USER_URL).header(AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required: send a valid token"));
    }

    @Test
    void loginIsPublicAndReachesTheValidationWithoutToken() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getClientPhoneWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get(CLIENT_PHONE_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getClientPhoneWithClientTokenReturns403() throws Exception {
        mockMvc.perform(get(CLIENT_PHONE_URL).header(AUTHORIZATION, bearerTokenFor("CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getClientPhoneWithOwnerTokenReturns403() throws Exception {
        mockMvc.perform(get(CLIENT_PHONE_URL).header(AUTHORIZATION, bearerTokenFor("OWNER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getClientPhoneWithAdminTokenReturns403() throws Exception {
        mockMvc.perform(get(CLIENT_PHONE_URL).header(AUTHORIZATION, bearerTokenFor("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getClientPhoneWithEmployeeTokenReturns200() throws Exception {
        when(userHandler.getClientPhone(21L)).thenReturn(new UserPhoneResponseDto("+573005698325"));

        mockMvc.perform(get(CLIENT_PHONE_URL).header(AUTHORIZATION, bearerTokenFor("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+573005698325"));
    }

    @Test
    void postClientsIsStillPublicEvenThoughTheClientPhoneIsOnlyForEmployees() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
