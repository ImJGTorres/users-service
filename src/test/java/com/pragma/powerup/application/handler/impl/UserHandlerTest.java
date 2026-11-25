package com.pragma.powerup.application.handler.impl;

import com.pragma.powerup.application.dto.request.AccountRequestDto;
import com.pragma.powerup.application.dto.request.UserRequestDto;
import com.pragma.powerup.application.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.application.dto.response.UserResponseDto;
import com.pragma.powerup.application.dto.response.UserRoleResponseDto;
import com.pragma.powerup.application.mapper.IUserRequestMapper;
import com.pragma.powerup.application.mapper.IUserResponseMapper;
import com.pragma.powerup.domain.api.IUserServicePort;
import com.pragma.powerup.domain.exception.UserAlreadyExistsException;
import com.pragma.powerup.domain.exception.UserNotFoundException;
import com.pragma.powerup.domain.model.UserModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserHandlerTest {

    @Mock
    private IUserServicePort userServicePort;

    @Mock
    private IUserRequestMapper userRequestMapper;

    @Mock
    private IUserResponseMapper userResponseMapper;

    @InjectMocks
    private UserHandler userHandler;


    @Test
    void saveOwnerMapsRequestCallsServicePortAndReturnsMappedResponse() {
        UserRequestDto request = new UserRequestDto();
        UserModel modelToSave = new UserModel();
        UserModel savedModel = new UserModel();
        UserResponseDto expectedResponse = new UserResponseDto();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveOwner(modelToSave)).thenReturn(savedModel);
        when(userResponseMapper.toResponse(savedModel)).thenReturn(expectedResponse);

        UserResponseDto result = userHandler.saveOwner(request);

        assertSame(expectedResponse, result);
        verify(userServicePort).saveOwner(modelToSave);
    }

    @Test
    void saveOwnerWhenServicePortThrowsPropagatesExceptionWithoutMappingResponse() {
        UserRequestDto request = new UserRequestDto();
        UserModel modelToSave = new UserModel();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveOwner(modelToSave))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        assertThrows(UserAlreadyExistsException.class, () -> userHandler.saveOwner(request));
        verifyNoInteractions(userResponseMapper);
    }

    @Test
    void saveEmployeeMapsRequestCallsServicePortAndReturnsMappedResponse() {
        AccountRequestDto request = new AccountRequestDto();
        UserModel modelToSave = new UserModel();
        UserModel savedModel = new UserModel();
        UserResponseDto expectedResponse = new UserResponseDto();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveEmployee(modelToSave)).thenReturn(savedModel);
        when(userResponseMapper.toResponse(savedModel)).thenReturn(expectedResponse);

        UserResponseDto result = userHandler.saveEmployee(request);

        assertSame(expectedResponse, result);
        verify(userServicePort).saveEmployee(modelToSave);
        verify(userServicePort, never()).saveOwner(any());
    }

    @Test
    void saveEmployeeWhenServicePortThrowsPropagatesExceptionWithoutMappingResponse() {
        AccountRequestDto request = new AccountRequestDto();
        UserModel modelToSave = new UserModel();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveEmployee(modelToSave))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        assertThrows(UserAlreadyExistsException.class, () -> userHandler.saveEmployee(request));
        verifyNoInteractions(userResponseMapper);
    }

    @Test
    void saveClientMapsRequestCallsServicePortAndReturnsMappedResponse() {
        AccountRequestDto request = new AccountRequestDto();
        UserModel modelToSave = new UserModel();
        UserModel savedModel = new UserModel();
        UserResponseDto expectedResponse = new UserResponseDto();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveClient(modelToSave)).thenReturn(savedModel);
        when(userResponseMapper.toResponse(savedModel)).thenReturn(expectedResponse);

        UserResponseDto result = userHandler.saveClient(request);

        assertSame(expectedResponse, result);
        verify(userServicePort).saveClient(modelToSave);
        verify(userServicePort, never()).saveOwner(any());
        verify(userServicePort, never()).saveEmployee(any());
    }

    @Test
    void saveClientWhenServicePortThrowsPropagatesExceptionWithoutMappingResponse() {
        AccountRequestDto request = new AccountRequestDto();
        UserModel modelToSave = new UserModel();
        when(userRequestMapper.toUser(request)).thenReturn(modelToSave);
        when(userServicePort.saveClient(modelToSave))
                .thenThrow(new UserAlreadyExistsException("A user with this email already exists"));

        assertThrows(UserAlreadyExistsException.class, () -> userHandler.saveClient(request));
        verifyNoInteractions(userResponseMapper);
    }

    @Test
    void getUserByIdCallsServicePortAndReturnsMappedRoleResponse() {
        UserModel user = new UserModel();
        UserRoleResponseDto expectedResponse = new UserRoleResponseDto();
        when(userServicePort.getUserById(1L)).thenReturn(user);
        when(userResponseMapper.toRoleResponse(user)).thenReturn(expectedResponse);

        UserRoleResponseDto result = userHandler.getUserById(1L);

        assertSame(expectedResponse, result);
        verify(userServicePort).getUserById(1L);
    }

    @Test
    void getUserByIdWhenServicePortThrowsPropagatesExceptionWithoutMappingResponse() {
        when(userServicePort.getUserById(99L))
                .thenThrow(new UserNotFoundException("The requested user does not exist"));

        assertThrows(UserNotFoundException.class, () -> userHandler.getUserById(99L));

        verifyNoInteractions(userResponseMapper);
    }

    @Test
    void getClientPhoneAsksTheServicePortAndReturnsThePhoneInsideTheResponse() {
        when(userServicePort.getClientPhone(21L)).thenReturn("+573005698325");

        UserPhoneResponseDto result = userHandler.getClientPhone(21L);

        assertEquals("+573005698325", result.getPhone());
        verify(userServicePort).getClientPhone(21L);
    }

    @Test
    void getClientPhoneWhenServicePortThrowsPropagatesTheException() {
        when(userServicePort.getClientPhone(99L))
                .thenThrow(new UserNotFoundException("The requested client does not exist"));

        assertThrows(UserNotFoundException.class, () -> userHandler.getClientPhone(99L));
    }
}
