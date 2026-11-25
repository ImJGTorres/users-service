package com.pragma.powerup.domain.api;

import com.pragma.powerup.domain.model.UserModel;


public interface IUserServicePort {

    UserModel saveOwner(UserModel userModel);

    UserModel saveEmployee(UserModel userModel);

    UserModel saveClient(UserModel userModel);

    UserModel getUserById(Long id);

    String getClientPhone(Long id);
}