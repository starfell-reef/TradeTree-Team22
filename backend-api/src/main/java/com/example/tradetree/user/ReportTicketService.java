package com.example.tradetree.user;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportTicketService {

	private final ReportTicketRepository repository;
	private final UserProfileService userProfileService;

	public ReportTicketService(ReportTicketRepository repository, UserProfileService userProfileService) {
		this.repository = repository;
		this.userProfileService = userProfileService;
	}

	@Transactional
	public ReportResponse create(
			UUID reporterId,
			String targetType,
			String targetName,
			String reason,
			String details) {
		UserProfile reporter = userProfileService.requireUser(reporterId);
		ReportTicket ticket = repository.save(new ReportTicket(
				reporter,
				ReportTicket.TargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT)),
				targetName.trim(),
				reason.trim(),
				details.trim()));
		return toResponse(ticket);
	}

	@Transactional(readOnly = true)
	public List<ReportResponse> findMine(UUID reporterId) {
		return repository.findAllByReporter_IdOrderByCreatedAtDesc(reporterId).stream()
				.map(ReportTicketService::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ReportResponse> findAll() {
		return repository.findAllByOrderByCreatedAtDesc().stream()
				.map(ReportTicketService::toResponse)
				.toList();
	}

	@Transactional
	public ReportResponse resolve(UUID ticketId) {
		ReportTicket ticket = repository.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found."));
		ticket.resolve();
		return toResponse(ticket);
	}

	private static ReportResponse toResponse(ReportTicket ticket) {
		return new ReportResponse(
				ticket.getId(),
				ticket.getTargetType().name(),
				ticket.getTargetName(),
				ticket.getReason(),
				ticket.getDetails(),
				ticket.getStatus().name(),
				ticket.getReporter().getUsername(),
				ticket.getCreatedAt());
	}

	public record ReportResponse(
			UUID id,
			String targetType,
			String targetName,
			String reason,
			String details,
			String status,
			String reporterUsername,
			Instant createdAt) {
	}
}
