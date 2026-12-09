package com.example.tradetree.user;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportTicketRepository extends JpaRepository<ReportTicket, UUID> {

	List<ReportTicket> findAllByReporter_IdOrderByCreatedAtDesc(UUID reporterId);

	List<ReportTicket> findAllByOrderByCreatedAtDesc();
}
