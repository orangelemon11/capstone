package org.example.services;


import org.example.dto.ChatMessageResponse;
import org.example.models.*;
import org.example.repositories.ChatMessageRepository;
import org.example.repositories.NotificationRepository;
import org.example.repositories.TicketRepository;
import org.example.repositories.UserRepository;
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
public class ChatMessageServiceTest {

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private ChatMessageService chatMessageService;

    private Ticket ticket;
    private User customerUser;
    private User agentUser;

    @BeforeEach
    void setUp() {

        customerUser = new User();
        customerUser.setId(1L);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setUser(customerUser);

        agentUser = new User();
        agentUser.setId(3L);

        Agent agent = new Agent();
        agent.setId(1L);
        agent.setUser(agentUser);

        ticket = new Ticket();
        ticket.setId(10L);
        ticket.setCustomer(customer);
        ticket.setAssignedAgent(agent);
    }

    @Test
    void shouldSendMessageSuccessfully() {

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(customerUser));

        when(chatMessageRepository.save(any(ChatMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChatMessageResponse response = chatMessageService.sendMessage(
                10L,
                1L,
                "internet is not working"
        );

        assertEquals(10L, response.ticketId());
        assertEquals(1L, response.senderUserId());
        assertEquals("internet is not working", response.message());
        assertFalse(response.read());

        verify(chatMessageRepository).save(any(ChatMessage.class));
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void shouldThrowExceptionWhenSendingMessageToNonExistingTicket() {

        when(ticketRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatMessageService.sendMessage(
                        999L,
                        1L,
                        "Internet is not working"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(chatMessageRepository, never()).save(any(ChatMessage.class));
        verify(notificationRepository, never()).save(any(Notification.class));

    }

    @Test
    void shouldMarkMessageAsReadSuccessfully() {

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(5L);
        chatMessage.setTicket(ticket);
        chatMessage.setSenderUser(customerUser);
        chatMessage.setMessage("Internet is not working");
        chatMessage.setRead(false);

        when(chatMessageRepository.findById(5L))
                .thenReturn(Optional.of(chatMessage));

        when(chatMessageRepository.save(any(ChatMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChatMessageResponse response = chatMessageService.markAsRead(
                10L,
                5L,
                3L
        );

        assertTrue(response.read());
        assertTrue(chatMessage.getRead());

        verify(chatMessageRepository).save(any(ChatMessage.class));

    }

    @Test
    void shouldThrowExceptionWhenMarkingOwnMessageAsRead() {

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(5L);
        chatMessage.setTicket(ticket);
        chatMessage.setSenderUser(customerUser);
        chatMessage.setMessage("Internet is not working");
        chatMessage.setRead(false);

        when(chatMessageRepository.findById(5L))
                .thenReturn(Optional.of(chatMessage));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatMessageService.markAsRead(10L, 5L, 1L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertFalse(chatMessage.getRead());

        verify(chatMessageRepository, never()).save(any(ChatMessage.class));

    }

    @Test
    void shouldThrowExceptionWhenOutsiderMarksAsRead() {

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(5L);
        chatMessage.setTicket(ticket);
        chatMessage.setSenderUser(customerUser);
        chatMessage.setMessage("Test");
        chatMessage.setRead(false);

        when(chatMessageRepository.findById(5L))
                .thenReturn(Optional.of(chatMessage));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatMessageService.markAsRead(10L, 5L, 99L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        assertFalse(chatMessage.getRead());

        verify(chatMessageRepository, never()).save(any(ChatMessage.class));
    }

    @Test
    void shouldSendMessageWhenTicketHasNoAssignedAgent() {

        ticket.setAssignedAgent(null);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(customerUser));

        when(chatMessageRepository.save(any(ChatMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChatMessageResponse response = chatMessageService.sendMessage(
                10L,
                1L,
                "I need help"
        );

        assertEquals("I need help", response.message());
        assertFalse(response.read());

        verify(chatMessageRepository).save(any(ChatMessage.class));
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void shouldThrowExceptionWhenOutsiderSendsMessage() {

        ticket.setAssignedAgent(null);

        User outsider = new User();
        outsider.setId(99L);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(userRepository.findById(99L))
                .thenReturn(Optional.of(outsider));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatMessageService.sendMessage(
                        10L,
                        99L,
                        "I need help"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(chatMessageRepository, never()).save(any(ChatMessage.class));
        verify(notificationRepository, never()).save(any(Notification.class));

    }
}
