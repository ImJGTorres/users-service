package com.pragma.powerup.infrastructure.input.rest;

import com.pragma.powerup.application.dto.request.AccountRequestDto;
import com.pragma.powerup.application.dto.request.UserRequestDto;
import com.pragma.powerup.application.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.application.dto.response.UserResponseDto;
import com.pragma.powerup.application.dto.response.UserRoleResponseDto;
import com.pragma.powerup.application.handler.IUserHandler;
import com.pragma.powerup.domain.exception.RoleNotFoundException;
import com.pragma.powerup.domain.exception.UnderageUserException;
import com.pragma.powerup.domain.exception.UserAlreadyExistsException;
import com.pragma.powerup.domain.exception.UserNotFoundException;
import com.pragma.powerup.infrastructure.exceptionhandler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserRestControllerTest {

    private static final String OWNERS_URL = "/api/v1/owners";
    private static final String EMPLOYEES_URL = "/api/v1/employees";
    private static final String CLIENTS_URL = "/api/v1/clients";
    private static final String USER_BY_ID_URL = "/api/v1/users/{id}";
    private static final String CLIENT_PHONE_URL = "/api/v1/clients/{id}/phone";
    private static final String VALID_DOCUMENT = "1234567890";
    private static final String VALID_PHONE = "+573005698325";
    private static final String VALID_EMAIL = "ana.gomez@correo.com";

    @Mock
    private IUserHandler userHandler;

    @InjectMocks
    private UserRestController userRestController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userRestController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void saveOwnerWithValidRequestReturns201AndTheCreatedOwnerWithoutPassword() throws Exception {
        UserResponseDto response = new UserResponseDto();
        response.setName("Ana");
        response.setLastName("Gomez");
        response.setId(11L);
        response.setEmail(VALID_EMAIL);
        response.setRole("OWNER");
        when(userHandler.saveOwner(any(UserRequestDto.class))).thenReturn(response);

        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(VALID_EMAIL))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void saveOwnerWithNonNumericIdentityDocumentReturns400() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson("12345ABC", VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.identityDocument").value("must contain only digits"));

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveOwnerWithPhoneLongerThan13CharactersReturns400() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, "+5730056983251", VALID_EMAIL)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.phone").exists());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveOwnerWithMalformedEmailReturns400() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, "not-an-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").exists());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveOwnerWithEmptyBodyReturns400ReportingEveryRequiredField() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.lastName").exists())
                .andExpect(jsonPath("$.identityDocument").exists())
                .andExpect(jsonPath("$.phone").exists())
                .andExpect(jsonPath("$.birthDate").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveOwnerWhenUserIsUnderageReturns400WithTheDomainMessage() throws Exception {
        when(userHandler.saveOwner(any(UserRequestDto.class))).thenThrow(new UnderageUserException("The user must be of legal age"));

        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The user must be of legal age"));
    }

    @Test
    void saveOwnerWhenUserAlreadyExistsReturns409WithTheDomainMessage() throws Exception {
        when(userHandler.saveOwner(any(UserRequestDto.class)))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A user with this email already exists"));
    }

    @Test
    void saveOwnerWhenOwnerRoleIsMissingReturns404() throws Exception {
        when(userHandler.saveOwner(any(UserRequestDto.class))).thenThrow(new RoleNotFoundException("The requested role does not exist"));

        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The requested role does not exist"));
    }

    @Test
    void saveEmployeeWithValidRequestReturns201AndTheCreatedEmployeeWithoutPassword() throws Exception {
        UserResponseDto response = new UserResponseDto();
        response.setName("Ana");
        response.setLastName("Gomez");
        response.setId(12L);
        response.setEmail(VALID_EMAIL);
        response.setRole("EMPLOYEE");
        when(userHandler.saveEmployee(any(AccountRequestDto.class))).thenReturn(response);

        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(VALID_EMAIL))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userHandler, never()).saveOwner(any());
    }

    @Test
    void saveEmployeeWithNonNumericIdentityDocumentReturns400() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson("12345ABC", VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.identityDocument").value("must contain only digits"));

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveEmployeeWithEmptyBodyReturns400ReportingEveryRequiredFieldButNotTheBirthDate() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.lastName").exists())
                .andExpect(jsonPath("$.identityDocument").exists())
                .andExpect(jsonPath("$.phone").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists())
                .andExpect(jsonPath("$.birthDate").doesNotExist());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveEmployeeIgnoresABirthDateSentInTheBody() throws Exception {
        when(userHandler.saveEmployee(any(AccountRequestDto.class))).thenReturn(new UserResponseDto());

        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildRequestJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isCreated());
    }

    @Test
    void saveEmployeeWhenUserAlreadyExistsReturns409WithTheDomainMessage() throws Exception {
        when(userHandler.saveEmployee(any(AccountRequestDto.class)))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A user with this email already exists"));
    }

    @Test
    void saveClientWithValidRequestReturns201AndTheCreatedClientWithoutPassword() throws Exception {
        UserResponseDto response = new UserResponseDto();
        response.setName("Luis");
        response.setId(13L);
        response.setEmail(VALID_EMAIL);
        response.setRole("CLIENT");
        when(userHandler.saveClient(any(AccountRequestDto.class))).thenReturn(response);

        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(VALID_EMAIL))
                .andExpect(jsonPath("$.role").value("CLIENT"))
                .andExpect(jsonPath("$.id").value(13))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userHandler, never()).saveOwner(any());
        verify(userHandler, never()).saveEmployee(any());
    }

    @Test
    void saveClientWithNonNumericIdentityDocumentReturns400() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson("12345ABC", VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.identityDocument").value("must contain only digits"));

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveClientWithEmptyBodyReturns400ReportingEveryRequiredFieldButNotTheBirthDate() throws Exception {
        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.lastName").exists())
                .andExpect(jsonPath("$.identityDocument").exists())
                .andExpect(jsonPath("$.phone").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists())
                .andExpect(jsonPath("$.birthDate").doesNotExist());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveClientIgnoresARoleSentInTheBodySoNobodyCanRegisterAsAdmin() throws Exception {
        when(userHandler.saveClient(any(AccountRequestDto.class))).thenReturn(new UserResponseDto());

        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Luis",
                                  "lastName": "Cliente",
                                  "identityDocument": "1234567890",
                                  "phone": "+573005698325",
                                  "email": "luis@correo.com",
                                  "password": "Clave12345",
                                  "role": "ADMIN",
                                  "roleId": 1
                                }
                                """))
                .andExpect(status().isCreated());

        verify(userHandler).saveClient(any(AccountRequestDto.class));
        verify(userHandler, never()).saveOwner(any());
        verify(userHandler, never()).saveEmployee(any());
    }

    @Test
    void saveClientWhenUserAlreadyExistsReturns409WithTheDomainMessage() throws Exception {
        when(userHandler.saveClient(any(AccountRequestDto.class)))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        mockMvc.perform(post(CLIENTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buildEmployeeJson(VALID_DOCUMENT, VALID_PHONE, VALID_EMAIL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A user with this email already exists"));
    }

    @Test
    void saveOwnerWithBrokenJsonReturns400WithAShortMessageAndNoInternalDetails() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or invalid JSON request"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveEmployeeWithAWrongTypeReturns400WithAShortMessageAndNoInternalDetails() throws Exception {
        mockMvc.perform(post(EMPLOYEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Ana\", \"phone\": {\"a\": 1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or invalid JSON request"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        verifyNoInteractions(userHandler);
    }

    @Test
    void saveOwnerWithAMisspelledBirthDateReturns400WithAShortMessage() throws Exception {
        mockMvc.perform(post(OWNERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Ana\", \"birthDate\": \"not-a-date\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or invalid JSON request"));

        verifyNoInteractions(userHandler);
    }

    private String buildEmployeeJson(String identityDocument, String phone, String email) {
        return """
                {
                  "name": "Luis",
                  "lastName": "Mesero",
                  "identityDocument": "%s",
                  "phone": "%s",
                  "email": "%s",
                  "password": "Clave12345"
                }
                """.formatted(identityDocument, phone, email);
    }

    private String buildRequestJson(String identityDocument, String phone, String email) {
        return """
                {
                  "name": "Ana",
                  "lastName": "Gomez",
                  "identityDocument": "%s",
                  "phone": "%s",
                  "birthDate": "1990-05-20",
                  "email": "%s",
                  "password": "Clave12345"
                }
                """.formatted(identityDocument, phone, email);
    }

    @Test
    void getUserByIdWhenUserExistsReturns200WithIdAndRoleOnly() throws Exception {
        UserRoleResponseDto response = new UserRoleResponseDto();
        response.setId(1L);
        response.setRole("OWNER");
        when(userHandler.getUserById(1L)).thenReturn(response);

        mockMvc.perform(get(USER_BY_ID_URL, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getUserByIdWhenUserDoesNotExistReturns404WithTheDomainMessage() throws Exception {
        when(userHandler.getUserById(99L))
                .thenThrow(new UserNotFoundException("The requested user does not exist"));

        mockMvc.perform(get(USER_BY_ID_URL, 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The requested user does not exist"));
    }

    @Test
    void getUserByIdWithNonNumericIdReturns400() throws Exception {
        mockMvc.perform(get(USER_BY_ID_URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));

        verifyNoInteractions(userHandler);
    }

    @Test
    void getClientPhoneReturns200WithOnlyThePhone() throws Exception {
        when(userHandler.getClientPhone(21L)).thenReturn(new UserPhoneResponseDto("+573005698325"));

        mockMvc.perform(get(CLIENT_PHONE_URL, 21L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+573005698325"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getClientPhoneWhenTheClientDoesNotExistReturns404WithTheDomainMessage() throws Exception {
        when(userHandler.getClientPhone(99L))
                .thenThrow(new UserNotFoundException("The requested client does not exist"));

        mockMvc.perform(get(CLIENT_PHONE_URL, 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The requested client does not exist"));
    }

    @Test
    void getClientPhoneWithNonNumericIdReturns400WithAShortMessage() throws Exception {
        mockMvc.perform(get(CLIENT_PHONE_URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));

        verifyNoInteractions(userHandler);
    }
}
