package org.example.services;

import org.example.models.Agent;
import org.example.models.Customer;
import org.example.models.User;
import org.example.models.UserRole;
import org.example.repositories.AgentRepository;
import org.example.repositories.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketAccessService {

    private final TicketService ticketService;
    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;

    public TicketAccessService(
            TicketService ticketService,
            CustomerRepository customerRepository,
            AgentRepository agentRepository
    ) {
        this.ticketService = ticketService;
        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
    }

    public void checkTicketAccess(Long ticketId, User user) {

        if (user.getRole() == UserRole.ADMIN) {
            return;
        }

        if (user.getRole() == UserRole.CUSTOMER
                && ticketService.isTicketOwner(ticketId, user.getId())) {
            return;
        }

        if (user.getRole() == UserRole.AGENT
                && ticketService.isAssignedAgent(ticketId, user.getId())) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
        );
    }

    public void checkTicketManagementAccess(Long ticketId, User user) {

        if (user.getRole() == UserRole.ADMIN) {
            return;
        }

        if (user.getRole() == UserRole.AGENT
                && ticketService.isAssignedAgent(ticketId, user.getId())) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
        );
    }

    public void checkTicketParticipantAccess(Long ticketId, User user) {

        if (user.getRole() == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ticket participants can perform this operation"
            );
        }

        checkTicketAccess(ticketId, user);
    }

    public void checkCustomerAccess(Long customerId, User user) {

        if (user.getRole() == UserRole.ADMIN) {
            return;
        }

        if (user.getRole() == UserRole.CUSTOMER) {

            Customer customer = customerRepository.findByUser_Id(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Customer not found"
                    ));

            if (customer.getId().equals(customerId)) {
                return;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
        );
    }

    public void checkAgentAccess(Long agentId, User user) {

        if (user.getRole() == UserRole.ADMIN) {
            return;
        }

        if (user.getRole() == UserRole.AGENT) {

            Agent agent = agentRepository.findByUser_Id(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Agent not found"
                    ));

            if (agent.getId().equals(agentId)) {
                return;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
        );
    }
}