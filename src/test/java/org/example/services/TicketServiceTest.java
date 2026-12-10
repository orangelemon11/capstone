package org.example.services;

import org.example.dto.TicketResponse;
import org.example.models.*;
import org.example.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class TicketServiceTest {

    @Mock
    TicketRepository ticketRepository;
    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private TicketStatusHistoryRepository ticketStatusHistoryRepository;

    @Mock
    private AgentRepository agentRepository;

    @Mock
    private TicketAssignmentHistoryRepository ticketAssignmentHistoryRepository;

    @InjectMocks
    private TicketService ticketService;

    private Ticket ticket;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);

        Customer customer = new Customer();
        customer.setUser(user);

        ticket = new Ticket();
        ticket.setId(10L);
        ticket.setCustomer(customer);
    }

    @Test
    void shouldReturnTrueWhenUserIsTicketOwner() {

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        boolean isTicketOwner = ticketService.isTicketOwner(10L, 1L);
        assertTrue(isTicketOwner);
    }

    @Test
    void shouldReturnFalseWhenUserIsNotTicketOwner() {

        Long userId = 11L;

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        boolean isTicketOwner = ticketService.isTicketOwner(10L, userId);
        assertFalse(isTicketOwner);
    }

    @Test
    void shouldThrowExceptionWhenTicketNotFound() {

        Long ticketId = 999L;

        when(ticketRepository.findById(ticketId))
                .thenReturn(Optional.empty());


        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ticketService.isTicketOwner(999L, 1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnTrueWhenAgentIsAssigned() {

        User agentUser = new User();
        agentUser.setId(3L);

        Agent agent = new Agent();
        agent.setId(1L);
        agent.setUser(agentUser);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        ticket.setAssignedAgent(agent);

        boolean isAssignedAgent = ticketService.isAssignedAgent(10L, 3L);

        assertTrue(isAssignedAgent);

    }

    @Test
    void shouldReturnFalseWhenAgentIsNotAssigned() {

        User user = new User();
        user.setId(3L);

        Agent agent = new Agent();
        agent.setId(10L);
        agent.setUser(user);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        boolean isAssignedAgent = ticketService.isAssignedAgent(10L, 3L);

        assertFalse(isAssignedAgent);
    }

    @Test
    void shouldThrowExceptionWhenCheckingAgentForNonExistingTicket() {


        when(ticketRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ticketService.isAssignedAgent(999L, 3L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldCreateTicketSuccessfully() {

        Customer customer = ticket.getCustomer();

        when(customerRepository.findByUser_Id(1L))
                .thenReturn(Optional.of(customer));

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = ticketService.createTicket(
                1L,
                "Internet problem",
                "Internet is not working",
                TicketPriority.HIGH,
                "NETWORK"
        );

        assertEquals("Internet problem", response.title());
        assertEquals("Internet is not working", response.description());
        assertEquals(TicketPriority.HIGH, response.priority());
        assertEquals("NETWORK", response.category());
        assertEquals(TicketStatus.OPEN, response.status());
        assertNull(response.assignedAgentId());
        verify(ticketRepository).save(any(Ticket.class));

    }

    @Test
    void shouldThrowExceptionWhenCustomerNotFound() {

        when(customerRepository.findByUser_Id(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ticketService.createTicket(
                        999L,
                        "Internet problem",
                        "Internet is not working",
                        TicketPriority.HIGH,
                        "NETWORK"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(ticketRepository, never()).save(any(Ticket.class));
    }

    @Test
    void shouldUpdateTicketStatusSuccessfully() {

        ticket.setStatus(TicketStatus.OPEN);

        User agentUser = new User();
        agentUser.setId(3L);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(agentUser));

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = ticketService.updateStatus(
                10L,
                TicketStatus.IN_PROGRESS,
                3L
        );

        assertEquals(TicketStatus.IN_PROGRESS, response.status());

        verify(ticketStatusHistoryRepository).save(any(TicketStatusHistory.class));
        verify(ticketRepository).save(any(Ticket.class));
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void shouldNotUpdateTicketWhenStatusIsTheSame() {

        ticket.setStatus(TicketStatus.OPEN);

        User agentUser = new User();
        agentUser.setId(3L);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(agentUser));

        TicketResponse response = ticketService.updateStatus(
                10L,
                TicketStatus.OPEN,
                3L
        );

        assertEquals(TicketStatus.OPEN, response.status());

        verify(ticketRepository, never()).save(any(Ticket.class));
        verify(ticketStatusHistoryRepository, never()).save(any(TicketStatusHistory.class));
        verify(notificationRepository, never()).save(any(Notification.class));

    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingTicket() {
        when(ticketRepository.findById(999L))
                .thenReturn(Optional.empty());


        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ticketService.updateStatus(
                        999L,
                        TicketStatus.IN_PROGRESS,
                        3L
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(ticketRepository, never()).save(any(Ticket.class));
        verify(ticketStatusHistoryRepository, never()).save(any(TicketStatusHistory.class));
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void shouldAssignTicketToAnotherAgent() {

        User piotr = new User();
        piotr.setId(3L);

        Agent previousAgent = new Agent();
        previousAgent.setId(1L);
        previousAgent.setUser(piotr);

        User kasia = new User();
        kasia.setId(4L);

        Agent newAgent = new Agent();
        newAgent.setId(2L);
        newAgent.setUser(kasia);

        ticket.setAssignedAgent(previousAgent);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(agentRepository.findById(2L))
                .thenReturn(Optional.of(newAgent));

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(piotr));

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = ticketService.assignAgent(
                10L,
                2L,
                3L
        );

        assertEquals(2L, response.assignedAgentId());

        ArgumentCaptor<TicketAssignmentHistory> historyArgumentCaptor =
                ArgumentCaptor.forClass(TicketAssignmentHistory.class);

        verify(ticketRepository).save(any(Ticket.class));
        verify(notificationRepository).save(any(Notification.class));

        verify(ticketAssignmentHistoryRepository).save(historyArgumentCaptor.capture());

        TicketAssignmentHistory history = historyArgumentCaptor.getValue();

        assertEquals(1L, history.getPreviousAgent().getId());
        assertEquals(2L, history.getNewAgent().getId());
        assertEquals(3L, history.getChangedBy().getId());
        assertEquals(10L, history.getTicket().getId());
        assertNotNull(history.getChangedAt());
    }

    @Test
    void shouldNotAssignAgentWhenAgentIsTheSame() {

        User piotr = new User();
        piotr.setId(3L);

        Agent agent = new Agent();
        agent.setId(1L);
        agent.setUser(piotr);

        ticket.setAssignedAgent(agent);

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(agentRepository.findById(1L))
                .thenReturn(Optional.of(agent));

        TicketResponse response = ticketService.assignAgent(
                10L,
                1L,
                3L
        );

        assertEquals(1L, response.assignedAgentId());

        verify(ticketRepository, never()).save(any(Ticket.class));

        verify(ticketAssignmentHistoryRepository, never())
                .save(any(TicketAssignmentHistory.class));

        verify(notificationRepository, never())
                .save(any(Notification.class));

    }

    @Test
    void shouldThrowExceptionWhenAgentNotFound() {

        when(ticketRepository.findById(10L))
                .thenReturn(Optional.of(ticket));

        when(agentRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ticketService.assignAgent(10L, 999L, 3L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(ticketRepository, never()).save(any(Ticket.class));

        verify(ticketAssignmentHistoryRepository, never())
                .save(any(TicketAssignmentHistory.class));

        verify(notificationRepository, never())
                .save(any(Notification.class));


    }

}