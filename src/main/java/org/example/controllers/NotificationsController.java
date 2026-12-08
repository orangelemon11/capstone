package org.example.controllers;


import org.example.dto.NotificationResponse;
import org.example.models.User;
import org.example.repositories.UserRepository;
import org.example.services.CurrentUserService;
import org.example.services.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationsController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationsController(
            NotificationService notificationService,
            CurrentUserService currentUserService
    ) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/user/{userId}/unread")
    public List<NotificationResponse> getUserNotificationsReadFalse(
            @PathVariable Long userId,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        if(!user.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return notificationService.getUserNotificationsReadFalse(userId);
    }

    @GetMapping("/user/{userId}")
    public List<NotificationResponse> getUserNotification(
            @PathVariable Long userId,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        if(!user.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return notificationService.getUserNotifications(userId);
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(
            @PathVariable Long notificationId,
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        return notificationService.markAsRead(notificationId, user.getId());
    }
}
