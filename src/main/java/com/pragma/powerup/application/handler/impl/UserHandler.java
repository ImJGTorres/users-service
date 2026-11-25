package com.pragma.powerup.application.handler.impl;

import com.pragma.powerup.application.dto.request.AccountRequestDto;
import com.pragma.powerup.application.dto.request.UserRequestDto;
import com.pragma.powerup.application.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.application.dto.response.UserResponseDto;
import com.pragma.powerup.application.dto.response.UserRoleResponseDto;
import com.pragma.powerup.application.handler.IUserHandler;
import com.pragma.powerup.application.mapper.IUserRequestMapper;
import com.pragma.powerup.application.mapper.IUserResponseMapper;
import com.pragma.powerup.domain.api.IUserServicePort;
import com.pragma.powerup.domain.model.UserModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserHandler implements IUserHandler {

    private final IUserServicePort userServicePort;
    private final IUserRequestMapper userRequestMapper;
    private final IUserResponseMapper userResponseMapper;

    @Override
    public UserResponseDto saveOwner(UserRequestDto userRequestDto) {
        UserModel userModel = userRequestMapper.toUser(userRequestDto);
        return userResponseMapper.toResponse(userServicePort.saveOwner(userModel));
    }

    @Override
    public UserResponseDto saveEmployee(AccountRequestDto accountRequestDto) {
        UserModel userModel = userRequestMapper.toUser(accountRequestDto);
        return userResponseMapper.toResponse(userServicePort.saveEmployee(userModel));
    }

    @Override
    public UserResponseDto saveClient(AccountRequestDto accountRequestDto) {
        UserModel userModel = userRequestMapper.toUser(accountRequestDto);
        return userResponseMapper.toResponse(userServicePort.saveClient(userModel));
    }

    @Override
    public UserRoleResponseDto getUserById(Long id) {
        return userResponseMapper.toRoleResponse(userServicePort.getUserById(id));
    }

    @Override
    public UserPhoneResponseDto getClientPhone(Long id) {
        return new UserPhoneResponseDto(userServicePort.getClientPhone(id));
    }
}