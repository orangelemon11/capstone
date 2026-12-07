package org.example.controllers;


import jakarta.validation.Valid;
import org.example.dto.*;
import org.example.models.*;
import org.example.services.ChatMessageService;
import org.example.services.CurrentUserService;
import org.example.services.TicketAccessService;
import org.example.services.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.constraints.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final ChatMessageService chatService;
    private final CurrentUserService currentUserService;
    private final TicketAccessService ticketAccessService;
    private static final Logger log = LoggerFactory.getLogger(TicketController.class);

    public TicketController(
            TicketService ticketService,
            ChatMessageService chatService,
            CurrentUserService currentUserService,
            TicketAccessService ticketAccessService
    ){
        this.chatService = chatService;
        this.ticketService = ticketService;
        this.currentUserService = currentUserService;
        this.ticketAccessService = ticketAccessService;
    }

    @GetMapping
    public List<TicketResponse> getAll(
            @RequestParam(required = false) TicketStatus status,
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        return ticketService.getTicketsForUser(user, status);
    }

    @GetMapping("/{id}")
    public TicketResponse getTicketById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        log.info("Tickets accessed by user: {}", authentication.getName());

        User user = currentUserService.getCurrentUser(authentication);

        log.info("User role: {}", user.getRole());

        TicketResponse ticket = ticketService.getById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        ticketAccessService.checkTicketAccess(id, user);

        return ticket;
    }

    @PostMapping
    public TicketResponse createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            Authentication authentication
    ){

        User user = currentUserService.getCurrentUser(authentication);

        if (user.getRole() != UserRole.CUSTOMER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot create a ticket"
            );
        }

        return ticketService.createTicket(
                user.getId(),
                request.title(),
                request.description(),
                request.priority(),
                request.category()
        );
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketManagementAccess(id, user);

        return ticketService.updateStatus(id, request.status(), user.getId());
    }

    @PatchMapping("/{id}/assign")
    public TicketResponse assignAgent(
            @PathVariable Long id,
            @Valid @RequestBody AssignAgentRequest request,
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketManagementAccess(id, user);

        return ticketService.assingAgent(id, request.agentId(), user.getId());
    }

    @GetMapping("/{id}/assigned-history")
    public List<TicketAssignmentHistoryResponse> getAssignedHistory(
            @PathVariable Long id,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketAccess(id, user);

        return ticketService.getAssignmentHistory(id);
    }

    @GetMapping("/agent/{agentId}")
    public List<TicketResponse> getByAgentId(
            @PathVariable Long agentId,
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkAgentAccess(agentId, user);

        return ticketService.getByAgentId(agentId);
    }

    @GetMapping("/customer/{customerId}")
    public List<TicketResponse> getByCustomerId(
            @PathVariable Long customerId,
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkCustomerAccess(customerId, user);

        return ticketService.getByCustomerId(customerId);
    }

    @GetMapping("/{id}/history")
    public List<TicketStatusHistoryResponse> getStatusHistory(
            @PathVariable Long id,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketAccess(id, user);

        return ticketService.getHistory(id);
    }

    @PostMapping("/{id}/messages")
    public ChatMessageResponse sendMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendMessageRequest request,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        if (user.getRole() == UserRole.CUSTOMER) {
            if (!ticketService.isTicketOwner(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "You're not authorized to send messages to this ticket");
            }
        }
        else if(user.getRole() == UserRole.AGENT) {
            if (!ticketService.isAssignedAgent(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "You're not authorized to send messages to this ticket");
            }
        }

        return chatService.sendMessage(
                id,
                user.getId(),
                request.message()
        );
    }

    @GetMapping("/{id}/messages")
    public List<ChatMessageResponse> getMessages(
            @PathVariable Long id,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketAccess(id, user);

        return chatService.getMessages(id);
    }

    @PatchMapping("/{ticketId}/messages/{messageId}/read")
    public ChatMessageResponse changeRead(
            @PathVariable Long ticketId,
            @PathVariable Long messageId,
            Authentication authentication
    ) {

        User user = currentUserService.getCurrentUser(authentication);

        ticketAccessService.checkTicketParticipantAccess(ticketId, user);

        return chatService.markAsRead(ticketId, messageId, user.getId());
    }

    @GetMapping("/stats")
    public TicketStatsResponse getTicketStats(
            Authentication authentication
    ) {
        User user = currentUserService.getCurrentUser(authentication);

        if(user.getRole() != UserRole.ADMIN && user.getRole() != UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return ticketService.getTicketStats();
    }

}
