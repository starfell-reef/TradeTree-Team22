package com.example.tradetree.user;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompletedReportTicketRepository extends JpaRepository<CompletedReportTicket, UUID> {

	List<CompletedReportTicket> findAllByReporter_IdOrderByCreatedAtDesc(UUID reporterId);

	List<CompletedReportTicket> findAllByOrderByCreatedAtDesc();
}
