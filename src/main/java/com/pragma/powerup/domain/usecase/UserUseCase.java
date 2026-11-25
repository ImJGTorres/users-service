package com.pragma.powerup.domain.usecase;

import com.pragma.powerup.domain.api.IUserServicePort;
import com.pragma.powerup.domain.exception.UnderageUserException;
import com.pragma.powerup.domain.exception.UserAlreadyExistsException;
import com.pragma.powerup.domain.exception.UserNotFoundException;
import com.pragma.powerup.domain.model.RoleName;
import com.pragma.powerup.domain.model.UserModel;
import com.pragma.powerup.domain.spi.IPasswordEncoderPort;
import com.pragma.powerup.domain.spi.IRolePersistencePort;
import com.pragma.powerup.domain.spi.IUserPersistencePort;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;

public class UserUseCase implements IUserServicePort {
    private static final int LEGAL_AGE = 18;
    private static final ZoneId COLOMBIA_ZONE = ZoneId.of("America/Bogota");
    private static final String UNDERAGE_MESSAGE = "The user must be of legal age";
    private static final String USER_NOT_FOUND_MESSAGE = "The requested user does not exist";
    private static final String CLIENT_NOT_FOUND_MESSAGE = "The requested client does not exist";

    private final IUserPersistencePort userPersistencePort;
    private final IRolePersistencePort rolePersistencePort;
    private final IPasswordEncoderPort passwordEncoderPort;

    public UserUseCase(IUserPersistencePort userPersistencePort,
                       IRolePersistencePort rolePersistencePort,
                       IPasswordEncoderPort passwordEncoderPort) {
        this.userPersistencePort = userPersistencePort;
        this.rolePersistencePort = rolePersistencePort;
        this.passwordEncoderPort = passwordEncoderPort;
    }

    @Override
    public UserModel saveOwner(UserModel userModel) {
        validateLegalAge(userModel.getBirthDate());
        return saveUserWithRole(userModel, RoleName.OWNER);
    }

    @Override
    public UserModel saveEmployee(UserModel userModel) {
        return saveUserWithRole(userModel, RoleName.EMPLOYEE);
    }

    @Override
    public UserModel saveClient(UserModel userModel) {
        return saveUserWithRole(userModel, RoleName.CLIENT);
    }

    @Override
    public UserModel getUserById(Long id) {
        return userPersistencePort.findUserById(id)
                .orElseThrow(() -> new UserNotFoundException(USER_NOT_FOUND_MESSAGE));
    }

    @Override
    public String getClientPhone(Long id) {
        return userPersistencePort.findUserById(id)
                .filter(user -> RoleName.CLIENT.name().equals(user.getRole().getName()))
                .map(UserModel::getPhone)
                .orElseThrow(() -> new UserNotFoundException(CLIENT_NOT_FOUND_MESSAGE));
    }

    private UserModel saveUserWithRole(UserModel userModel, RoleName roleName) {
        validateUniqueness(userModel);
        userModel.setRole(rolePersistencePort.getRoleByName(roleName));
        userModel.setPassword(passwordEncoderPort.encode(userModel.getPassword()));
        return userPersistencePort.saveUser(userModel);
    }

    private void validateLegalAge(LocalDate birthDate) {
        if (Period.between(birthDate, LocalDate.now(COLOMBIA_ZONE)).getYears() < LEGAL_AGE) {
            throw new UnderageUserException(UNDERAGE_MESSAGE);
        }
    }

    //se valida unicidad para que no existan dos usuarios iguales
    private void validateUniqueness(UserModel userModel) {
        if (userPersistencePort.existsByEmail(userModel.getEmail())) {
            throw new UserAlreadyExistsException("A user with this email already exists");
        }
        if (userPersistencePort.existsByIdentityDocument(userModel.getIdentityDocument())) {
            throw new UserAlreadyExistsException("A user with this identity document already exists");
        }
    }
}