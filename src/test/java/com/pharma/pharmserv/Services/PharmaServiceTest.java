package com.pharma.pharmserv.Services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.pharma.pharmserv.DTO.Request.PharmaRequest;
import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Repositories.PharmaRepository;
import com.pharma.pharmserv.Repositories.UserRepository;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class PharmaServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PharmaRepository pharmaRepository;

    @InjectMocks
    private PharmaService pharmaService;

    @BeforeEach
    void signIn() {
        SecurityContextHolder.getContext()
                .setAuthentication(new TestingAuthenticationToken("deleted-user", null, "ROLE_USER"));
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenOfDeletedUserCannotAddEntries() {
        when(userRepository.findByUserId("deleted-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pharmaService.addNewPharmaEntry(new PharmaRequest()))
                .isInstanceOf(CustomServiceException.class)
                .hasMessage("User is not authenticated.");
        verify(pharmaRepository, never()).save(any());
    }
}