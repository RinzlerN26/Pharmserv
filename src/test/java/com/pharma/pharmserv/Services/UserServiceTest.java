package com.pharma.pharmserv.Services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.pharma.pharmserv.DTO.Request.CreateUserRequest;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.Role;
import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Repositories.UserRepository;

@SuppressWarnings("null")
class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final UserService userService = new UserService(passwordEncoder);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "userRepository", userRepository);
    }

    @Test
    void newUserGetsUserRoleAndHashedPassword() {
        when(passwordEncoder.encode("password1")).thenReturn("hashed");

        userService.createNewUser(signupRequest());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getValue().getUserPass()).isEqualTo("hashed");
    }

    @Test
    void duplicateEmailIsNotSaved() {
        when(userRepository.existsByUserEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createNewUser(signupRequest()))
                .isInstanceOf(CustomServiceException.class)
                .hasMessage("Email already exists.");
        verify(userRepository, never()).save(any());
    }

    private CreateUserRequest signupRequest() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUserId("alice");
        request.setUserName("Alice");
        request.setUserEmail("alice@example.com");
        request.setUserPass("password1");
        return request;
    }
}