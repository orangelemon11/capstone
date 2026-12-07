package org.example.dto;

import jakarta.validation.constraints.NotNull;
import org.example.models.TicketStatus;

public record UpdateStatusRequest(
        @NotNull TicketStatus status
) {}