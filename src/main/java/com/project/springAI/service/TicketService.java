package com.project.springAI.service;

import com.project.springAI.dto.TicketRequest;
import com.project.springAI.dto.TicketResponse;
import com.project.springAI.entity.Ticket;
import com.project.springAI.entity.TicketPriority;
import com.project.springAI.entity.TicketStatus;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class TicketService {
    private final AtomicLong ticketIdCounter = new AtomicLong(1);
    private final List<Ticket> ticketDatabase = new ArrayList<>();
    
    public TicketResponse createTicket(TicketRequest request) {
        Ticket ticket = Ticket.builder()
                .id(ticketIdCounter.getAndIncrement())
                .title(request.getTitle())
                .description(request.getDescription())
                .status(TicketStatus.OPEN)
                .priority(TicketPriority.valueOf(request.getPriority().toUpperCase()))
                .assignedTo(request.getAssignedTo())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        ticketDatabase.add(ticket);
        return mapToResponse(ticket);
    }
    
    public TicketResponse getTicketSummary(Long ticketId) {
        return ticketDatabase.stream()
                .filter(t -> t.getId().equals(ticketId))
                .map(this::mapToResponse)
                .findFirst()
                .orElse(null);
    }
    
    public List<TicketResponse> getAllTickets() {
        return ticketDatabase.stream()
                .map(this::mapToResponse)
                .toList();
    }
    
    public TicketResponse updateTicketStatus(Long ticketId, String newStatus) {
        return ticketDatabase.stream()
                .filter(t -> t.getId().equals(ticketId))
                .map(t -> {
                    t.setStatus(TicketStatus.valueOf(newStatus.toUpperCase()));
                    t.setUpdatedAt(LocalDateTime.now());
                    return t;
                })
                .map(this::mapToResponse)
                .findFirst()
                .orElse(null);
    }
    
    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .status(ticket.getStatus().name())
                .priority(ticket.getPriority().name())
                .assignedTo(ticket.getAssignedTo())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }
}
