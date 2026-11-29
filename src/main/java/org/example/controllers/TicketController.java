package org.example.controllers;


import org.apache.coyote.Response;
import org.example.dto.*;
import org.example.models.*;
import org.example.repositories.AgentRepository;
import org.example.repositories.CustomerRepository;
import org.example.repositories.TicketAssignmentHistoryRepository;
import org.example.repositories.UserRepository;
import org.example.services.ChatMessageService;
import org.example.services.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.graphql.GraphQlProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    TicketService ticketService;
    private final ChatMessageService chatService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;
    private static final Logger log = LoggerFactory.getLogger(TicketController.class);

    public TicketController(
            TicketService ticketService,
            ChatMessageService chatService,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AgentRepository agentRepository
    ){
        this.chatService = chatService;
        this.ticketService = ticketService;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
    }

    @GetMapping
    public List<TicketResponse> getAll(
            @RequestParam(required = false) TicketStatus status,
            Authentication authentication
    ) {
        log.info("getAll method for the user: {}", authentication.getName());

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User Not found"));

        if(user.getRole() == UserRole.CUSTOMER) {

            List<TicketResponse> customersTickets = ticketService.getByCustomerUser(user.getId());

            if(status  != null) {
                  customersTickets = customersTickets
                          .stream()
                          .filter(ticketResponse -> ticketResponse.status().equals(status))
                          .toList();
            }

            return customersTickets;
        }

        else if(user.getRole() == UserRole.AGENT) {

            List<TicketResponse> agentsTickets = ticketService.getByAgentUser(user.getId());

            if(status != null) {
                agentsTickets = agentsTickets
                        .stream()
                        .filter(ticketResponse -> ticketResponse.status().equals(status))
                        .toList();
            }

            return agentsTickets;
        }

        else if (user.getRole() == UserRole.ADMIN) {

            if(status != null) {
                return ticketService.getByStatus(status);
            }
            return ticketService.getAll();
        }

        else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    @GetMapping("/{id}")
    public TicketResponse getTicketById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        log.info("Tickets accessed by user: {}", authentication.getName());

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        log.info("User role: {}", user.getRole());

        TicketResponse ticket = ticketService.getById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        if (user.getRole() == UserRole.CUSTOMER) {
            if(!ticketService.isTicketOwner(ticket.id(), user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        else if (user.getRole() == UserRole.AGENT) {
            if(!ticketService.isAssignedAgent(ticket.id(), user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ACCESS DENIED");
            }
        }


        return ticket;
    }

    @PostMapping
    public TicketResponse createTicket(
            @RequestBody CreateTicketResponse request,
            Authentication authentication
    ){

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if(user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot create a ticket");
        }
        else if(user.getRole() == UserRole.CUSTOMER) {
            Long customerUserId = user.getId();

            Customer customer = customerRepository.findByUser_Id(customerUserId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Customer not found"
                    ));

            if(!customer.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot create tickets as this person");
            }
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
            @RequestBody UpdateStatusRequest request,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if(user.getRole() == UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        else if(user.getRole() == UserRole.AGENT) {
            if (!ticketService.isAssignedAgent(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access Denied");
            }
        }
        return ticketService.updateStatus(id, request.status(), user.getId());
    }

    @PatchMapping("/{id}/assign")
    public TicketResponse assignAgent(
            @PathVariable Long id,
            @RequestBody AssignAgentRequest request,
            Authentication authentication
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == UserRole.AGENT) {
            if(!ticketService.isAssignedAgent(id, user.getId()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "One can change only its own tickets!");
        }
        else if(user.getRole() == UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return ticketService.assingAgent(id, request.agentId(), user.getId());
    }

    @GetMapping("/{id}/assigned-history")
    public List<TicketAssignmentHistoryResponse> getAssignedHistory(
            @PathVariable Long id,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == UserRole.CUSTOMER) {
            if (!ticketService.isTicketOwner(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You're not the owner of the ticket!");
            }
        }
        else if(user.getRole() == UserRole.AGENT) {
            if (!ticketService.isAssignedAgent(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not the currently assigned agent!");
            }
        }
        return ticketService.getAssignmentHistory(id);
    }

    @GetMapping("/agent/{agentId}")
    public List<TicketResponse> getByAgentId(
            @PathVariable Long agentId,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if(user.getRole() == UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        else if (user.getRole() == UserRole.AGENT) {
            Agent requestAgent = agentRepository.findByUser_Id(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));

            if(!requestAgent.getId().equals(agentId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        return ticketService.getByAgentId(agentId);
    }

    @GetMapping("/customer/{customerId}")
    public List<TicketResponse> getByCustomerId(
            @PathVariable Long customerId,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not foudn"));

        if(user.getRole() == UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if(user.getRole() == UserRole.CUSTOMER) {
            Customer customerByUser = customerRepository.findByUser_Id(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

            if(!customerByUser.getId().equals(customerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        return ticketService.getByCustomerId(customerId);
    }

    @GetMapping("/{id}/history")
    public List<TicketStatusHistoryResponse> getStatusHistory(
            @PathVariable Long id,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if(user.getRole() == UserRole.CUSTOMER) {
            if(!ticketService.isTicketOwner(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        else if(user.getRole() == UserRole.AGENT) {
            if(!ticketService.isAssignedAgent(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        return ticketService.getHistory(id);
    }

    @PostMapping("/{id}/messages")
    public ChatMessageResponse sendMessage(
            @PathVariable Long id,
            @RequestBody SendMessageRequest request,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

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

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == UserRole.CUSTOMER) {
            if (!ticketService.isTicketOwner(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "You're not authorized to get messages to this ticket");
            }
        }
        else if(user.getRole() == UserRole.AGENT) {
            if (!ticketService.isAssignedAgent(id, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "You're not authorized to get messages to this ticket");
            }
        }


        return chatService.getMessages(id);
    }

    @PatchMapping("/{ticketId}/messages/{messageId}/read")
    public ChatMessageResponse changeRead(
            @PathVariable Long ticketId,
            @PathVariable Long messageId,
            Authentication authentication
    ) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if(user.getRole() == UserRole.CUSTOMER) {
            if(!ticketService.isTicketOwner(ticketId, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        else if(user.getRole() == UserRole.AGENT) {
            if(!ticketService.isAssignedAgent(ticketId, user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ticket participants can mark messages as read"
            );
        }

        return chatService.markAsRead(ticketId, messageId, user.getId());
    }

    @GetMapping("/stats")
    public TicketStatsResponse getTicketStats(
            Authentication authentication
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if(user.getRole() != UserRole.ADMIN && user.getRole() != UserRole.AGENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return ticketService.getTicketStats();
    }

    private record SendMessageRequest(
            String message
    ) {
    }

    private record AssignAgentRequest(
            Long agentId
    ){}
    private record CreateTicketResponse(
            Long currentUserId,
            String title,
            String description,
            TicketPriority priority,
            String category
    ){}

    private record UpdateStatusRequest(
            TicketStatus status
    ) {}
}
