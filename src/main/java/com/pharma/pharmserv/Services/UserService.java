package com.pharma.pharmserv.Services;

import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import com.pharma.pharmserv.Repositories.UserRepository;
import com.pharma.pharmserv.DTO.Request.AdminCreateUserRequest;
import com.pharma.pharmserv.DTO.Request.CreateUserRequest;
import com.pharma.pharmserv.DTO.Request.UserUpdateRequest;
import com.pharma.pharmserv.DTO.Response.AdminUserResponse;
import com.pharma.pharmserv.DTO.Response.UserResponse;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Exception.CustomServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public void createNewUser(CreateUserRequest userDetails) {
        if (userRepository.existsByUserId(userDetails.getUserId())) {
            throw new CustomServiceException(HttpStatus.CONFLICT, "User ID already exists.");
        }

        if (userRepository.existsByUserEmail(userDetails.getUserEmail())) {
            throw new CustomServiceException(HttpStatus.CONFLICT, "Email already exists.");
        }
        User n = new User();
        n.setUserName(userDetails.getUserName());
        n.setUserEmail(userDetails.getUserEmail());
        n.setUserId(userDetails.getUserId());
        n.setUserPass(passwordEncoder.encode(userDetails.getUserPass()));
        n.setRole(Role.USER);
        userRepository.save(n);
    }

    public Page<AdminUserResponse> getAllUsers(int page, int size, String search) {

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("id"));

        if (search == null || search.isBlank()) {
            return userRepository.findAll(pageable)
                    .map(user -> this.convertToAdminResponse(user));
        }

        return userRepository.search(search, pageable)
                .map(user -> this.convertToAdminResponse(user));
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            throw new CustomServiceException(HttpStatus.UNAUTHORIZED, "User is not authenticated.");
        }

        return userRepository.findByUserId(authentication.getName())
                .orElseThrow(() -> new CustomServiceException(
                        HttpStatus.UNAUTHORIZED, "User is not authenticated."));
    }

    public UserResponse getUserDetails(String userStringId) {
        User currentUser = getCurrentUser();

        if (currentUser.getRole() != Role.ADMIN
                && !currentUser.getUserId().equalsIgnoreCase(userStringId)) {
            throw new CustomServiceException(
                    HttpStatus.FORBIDDEN, "You are not allowed to view this user.");
        }

        User user = userRepository.findByUserId(userStringId)
                .orElseThrow(() -> new CustomServiceException(HttpStatus.NOT_FOUND, "User Not Found."));
        return this.convertToResponse(user);
    }

    public void updateUserById(
            Integer userId,
            UserUpdateRequest updatedUserDetails) {

        User currentUser = getCurrentUser();
        boolean isSelf = currentUser.getId().equals(userId);

        if (!isSelf && currentUser.getRole() != Role.ADMIN) {
            throw new CustomServiceException(
                    HttpStatus.FORBIDDEN, "You are not allowed to modify this user.");
        }

        User user = userRepository.findById(userId.intValue())
                .orElseThrow(() -> new CustomServiceException(HttpStatus.NOT_FOUND, "User Not Found."));

        if (updatedUserDetails.getUserName() != null) {
            user.setUserName(
                    updatedUserDetails.getUserName());
        }

        if (updatedUserDetails.getUserEmail() != null) {
            if (userRepository.existsByUserEmailAndIdNot(
                    updatedUserDetails.getUserEmail(), userId)) {
                throw new CustomServiceException(HttpStatus.CONFLICT, "Email already exists.");
            }
            user.setUserEmail(
                    updatedUserDetails.getUserEmail());
        }

        if (updatedUserDetails.getUserPass() != null) {
            if (isSelf && (updatedUserDetails.getCurrentPassword() == null
                    || !passwordEncoder.matches(
                            updatedUserDetails.getCurrentPassword(), user.getUserPass()))) {
                throw new CustomServiceException(
                        HttpStatus.BAD_REQUEST, "Current password is incorrect.");
            }
            user.setUserPass(
                    passwordEncoder.encode(
                            updatedUserDetails.getUserPass()));
        }
        userRepository.save(Objects.requireNonNull(user));
    }

    public void deleteUserById(Integer userId) {
        if (getCurrentUser().getId().equals(userId)) {
            throw new CustomServiceException(
                    HttpStatus.BAD_REQUEST, "You cannot delete your own account.");
        }

        userRepository.findById(userId.intValue())
                .orElseThrow(() -> new CustomServiceException(HttpStatus.NOT_FOUND, "User Not Found."));

        userRepository.deleteById(userId.intValue());
        return;
    }

    public void createUserAsAdmin(
            AdminCreateUserRequest userDetails) {

        if (userRepository.existsByUserId(
                userDetails.getUserId())) {

            throw new CustomServiceException(HttpStatus.CONFLICT, "User ID already exists.");
        }

        if (userRepository.existsByUserEmail(
                userDetails.getUserEmail())) {

            throw new CustomServiceException(HttpStatus.CONFLICT, "Email already exists.");
        }

        User user = new User();

        user.setUserName(userDetails.getUserName());
        user.setUserEmail(userDetails.getUserEmail());
        user.setUserId(userDetails.getUserId());

        user.setUserPass(
                passwordEncoder.encode(
                        userDetails.getUserPass()));

        user.setRole(userDetails.getRole());

        userRepository.save(user);
    }

    private UserResponse convertToResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUserName(),
                user.getUserEmail(),
                user.getUserId());
    }

    private AdminUserResponse convertToAdminResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getUserName(),
                user.getUserEmail(),
                user.getUserId(),
                user.getRole());
    }

}
