package org.example.integration;


import org.example.models.*;
import org.example.repositories.CustomerRepository;
import org.example.repositories.TicketRepository;
import org.example.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class TicketControllerIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {

        User user = new User();

        user.setEmail("customer@test.example");
        user.setPasswordHash(passwordEncoder.encode("Test1234!"));
        user.setFirstName("Jan");
        user.setLastName("Kowalski");
        user.setRole(UserRole.CUSTOMER);

        userRepository.save(user);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedWhenPasswordIsWrong() throws Exception {

        mockMvc.perform(get("/api/tickets")
                        .with(httpBasic(
                                "customer@test.example",
                                "WrongPassword"
                        )))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerRequestsStats() throws Exception{

        mockMvc.perform(get("/api/tickets/stats")
                .with(httpBasic(
                        "customer@test.example",
                        "Test1234!"
                ))).andExpect(status().isForbidden());

    }

    @Test
    void shouldReturnForbiddenWhenCustomerRequestsAnotherCustomerTickets() throws Exception {

        User anotherUser = new User();
        anotherUser.setEmail("another@test.example");
        anotherUser.setPasswordHash(passwordEncoder.encode("Test1234!"));
        anotherUser.setFirstName("Adam");
        anotherUser.setLastName("Nowak");
        anotherUser.setRole(UserRole.CUSTOMER);

        User savedUser = userRepository.save(anotherUser);

        Customer customer = new Customer();
        customer.setUser(savedUser);

        Customer savedCustomer = customerRepository.save(customer);

        Ticket anotherCustomerTicket = new Ticket();

        anotherCustomerTicket.setCustomer(savedCustomer);
        anotherCustomerTicket.setTitle("Printer is not working");
        anotherCustomerTicket.setDescription("Some problem with the printer");
        anotherCustomerTicket.setStatus(TicketStatus.OPEN);
        anotherCustomerTicket.setPriority(TicketPriority.HIGH);
        anotherCustomerTicket.setCategory("HARDWARE");

        Ticket savedTicket = ticketRepository.save(anotherCustomerTicket);

        mockMvc.perform(get("/api/tickets/" + savedTicket.getId())
                .with(httpBasic(
                        "customer@test.example",
                        "Test1234!"
                ))).andExpect(status().isForbidden());

    }

    @Test
    void shouldReturnBadRequestWhenTicketDataIsInvalid() throws Exception {

        String json = """
            {
                "title": "",
                "description": "Internet is not working",
                "priority": "HIGH",
                "category": "NETWORK"
            }
            """;

        mockMvc.perform(post("/api/tickets")
                        .with(csrf().asHeader())
                        .with(httpBasic(
                                "customer@test.example",
                                "Test1234!"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());

    }
    @Test
    void shouldReturnNotFoundWhenTicketDoesNotExist()
            throws Exception {

        mockMvc.perform(get("/api/tickets/999999")
                        .with(httpBasic(
                                "customer@test.example",
                                "Test1234!"
                        )))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Ticket not found"));
    }

    @Test
    void shouldReturnForbiddenWhenCsrfTokenIsMissing() throws Exception {

        String json = """
            {
                "title": "Internet problem",
                "description": "Internet is not working",
                "priority": "HIGH",
                "category": "NETWORK"
            }
            """;

        mockMvc.perform(post("/api/tickets")
                        .with(httpBasic(
                                "customer@test.example",
                                "Test1234!"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }


    @Test
    void shouldReturnForbiddenWhenCsrfTokenIsInvalid() throws Exception {
        String json = """
            {
                "title": "Internet problem",
                "description": "Internet is not working",
                "priority": "HIGH",
                "category": "NETWORK"
            }
            """;

        mockMvc.perform(post("/api/tickets")
                        .with(csrf().asHeader().useInvalidToken())
                        .with(httpBasic(
                                "customer@test.example",
                                "Test1234!"
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

}
