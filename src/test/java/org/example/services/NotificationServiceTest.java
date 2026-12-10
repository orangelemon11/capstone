package org.example.services;

import org.example.dto.NotificationResponse;
import org.example.models.Notification;
import org.example.models.NotificationType;
import org.example.models.User;
import org.example.repositories.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    private Notification notification;
    private User user;

    @BeforeEach
    void setUp() {

        user = new User();
        user.setId(1L);

        notification = new Notification();
        notification.setId(5L);
        notification.setUser(user);
        notification.setTitle("Status changed");
        notification.setMessage("Your ticket status has changed");
        notification.setType(NotificationType.STATUS_CHANGED);
        notification.setRead(false);
    }

    @Test
    void shouldMarkNotificationAsReadSuccessfully() {

        when(notificationRepository.findById(5L))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.markAsRead(5L, 1L);

        assertTrue(response.read());
        assertTrue(notification.getRead());

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void shouldThrowExceptionWhenNotificationBelongsToAnotherUser() {

        when(notificationRepository.findById(5L))
                .thenReturn(Optional.of(notification));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> notificationService.markAsRead(5L, 2L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertFalse(notification.getRead());

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void shouldThrowExceptionWhenNotificationNotFound() {

        when(notificationRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> notificationService.markAsRead(999L, 1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(notificationRepository, never()).save(any(Notification.class));
    }



}