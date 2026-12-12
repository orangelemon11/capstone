package org.example.services;


import org.example.dto.ChatMessageResponse;
import org.example.models.*;
import org.example.repositories.ChatMessageRepository;
import org.example.repositories.NotificationRepository;
import org.example.repositories.TicketRepository;
import org.example.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;

@Service
public class ChatMessageService {

    private final ChatMessageRepository chatMessageRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private static final Logger logger = LoggerFactory.getLogger(ChatMessageService.class);

    public ChatMessageService(
            ChatMessageRepository chatMessageRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository,
            NotificationRepository notificationRepository
    ) {
        this.chatMessageRepository = chatMessageRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public ChatMessageResponse sendMessage(
            Long ticketId,
            Long senderUserId,
            String message
    ) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        User user = userRepository.findById(senderUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is blank"
            );
        }

        boolean isCustomer = ticket.getCustomer().getUser().getId().equals(senderUserId);
        boolean isAgent = ticket.getAssignedAgent() != null && ticket.getAssignedAgent().getUser().getId().equals(senderUserId);

        if (!isCustomer && !isAgent) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied"
            );
        }

        if(ticket.getAssignedAgent() != null) {
            Notification notif = new Notification();

            if(isAgent) {
                notif.setUser(ticket.getCustomer().getUser());
            }
            else if (isCustomer) {
                notif.setUser(ticket.getAssignedAgent().getUser());
            }
            else {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Access denied"
                );
            }

            notif.setTitle(String.format("new update on the ticket with id: #" + ticketId));
            notif.setMessage(message);
            notif.setType(NotificationType.NEW_MESSAGE);
            notif.setTicket(ticket);
            notif.setRead(false);

            notificationRepository.save(notif);
        }

        ChatMessage chatMessage = new ChatMessage();

        chatMessage.setTicket(ticket);
        chatMessage.setSenderUser(user);
        chatMessage.setMessage(message);
        chatMessage.setRead(false);

        ChatMessage saved = chatMessageRepository.save(chatMessage);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(Long ticketId) {

        if (!ticketRepository.existsById(ticketId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found");
        }

        return chatMessageRepository.findByTicketIdOrderBySentAtAsc(ticketId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse markAsRead(Long ticketId, Long messageId, Long changedById) {

        ChatMessage chatMessage = chatMessageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Chat message not found"
                ));

        if(chatMessage.getSenderUser().getId().equals(changedById)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        Ticket ticket = chatMessage.getTicket();

        logger.info("Ticket id from ticket.getId {}", ticket.getId());
        logger.info("Ticket id from url {}", ticketId);

        if (!ticket.getId().equals(ticketId)) {
            logger.error("Wrong ticket id");
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }

        boolean isCustomer = ticket.getCustomer()
                .getUser().getId().equals(changedById);

        boolean isAgent = ticket.getAssignedAgent() != null
                && ticket.getAssignedAgent()
                .getUser().getId().equals(changedById);

        if(!isAgent && !isCustomer) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        chatMessage.setRead(true);

        var saved = chatMessageRepository.save(chatMessage);

        logger.info("read status fo the message with id {}, changed to true", messageId);

        return toResponse(saved);

    }


    private ChatMessageResponse toResponse(ChatMessage chatMessage) {
        return new ChatMessageResponse(
                chatMessage.getId(),
                chatMessage.getTicket().getId(),
                chatMessage.getSenderUser().getId(),
                chatMessage.getMessage(),
                chatMessage.getSentAt(),
                chatMessage.getRead()
        );
    }
}
