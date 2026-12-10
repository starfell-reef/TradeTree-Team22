package com.example.tradetree.user;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportTicketService {

	private final ReportTicketRepository repository;
	private final CompletedReportTicketRepository completedRepository;
	private final UserProfileService userProfileService;

	public ReportTicketService(
			ReportTicketRepository repository,
			CompletedReportTicketRepository completedRepository,
			UserProfileService userProfileService) {
		this.repository = repository;
		this.completedRepository = completedRepository;
		this.userProfileService = userProfileService;
	}

	@Transactional
	public ReportResponse create(
			UUID reporterId,
			String targetType,
			String targetName,
			String targetPath,
			String reason,
			String details) {
		UserProfile reporter = userProfileService.requireUser(reporterId);
		ReportTicket.TargetType parsedTargetType =
				ReportTicket.TargetType.valueOf(targetType.trim().toUpperCase(Locale.ROOT));
		String expectedTargetPath =
				parsedTargetType == ReportTicket.TargetType.LISTING ? "listing.html" : "profile.html";
		String resolvedTargetPath = targetPath == null ? expectedTargetPath : targetPath;
		if (!expectedTargetPath.equals(resolvedTargetPath)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target page does not match target type.");
		}
		ReportTicket ticket = repository.save(new ReportTicket(
				reporter,
				parsedTargetType,
				targetName.trim(),
				resolvedTargetPath,
				reason.trim(),
				details.trim()));
		return toResponse(ticket);
	}

	@Transactional(readOnly = true)
	public List<ReportResponse> findMine(UUID reporterId) {
		return Stream.concat(
						repository.findAllByReporter_IdOrderByCreatedAtDesc(reporterId).stream()
								.map(ReportTicketService::toResponse),
						completedRepository.findAllByReporter_IdOrderByCreatedAtDesc(reporterId).stream()
								.map(ReportTicketService::toResponse))
				.sorted(Comparator.comparing(ReportResponse::createdAt).reversed())
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ReportResponse> findAll() {
		return Stream.concat(
						repository.findAllByOrderByCreatedAtDesc().stream().map(ReportTicketService::toResponse),
						completedRepository.findAllByOrderByCreatedAtDesc().stream()
								.map(ReportTicketService::toResponse))
				.sorted(Comparator.comparing(ReportResponse::createdAt).reversed())
				.toList();
	}

	@Transactional
	public ReportResponse resolve(UUID ticketId) {
		ReportTicket ticket = repository.findById(ticketId).orElse(null);
		if (ticket == null) {
			return completedRepository.findById(ticketId)
					.map(ReportTicketService::toResponse)
					.orElseThrow(() -> reportNotFound());
		}

		ticket.resolve();
		CompletedReportTicket completedTicket =
				completedRepository.save(new CompletedReportTicket(ticket, Instant.now()));
		repository.delete(ticket);
		return toResponse(completedTicket);
	}

	@Transactional
	public void delete(UUID ticketId, UUID reporterId) {
		ReportTicket ticket = repository.findById(ticketId).orElse(null);
		if (ticket != null) {
			if (!ticket.getReporter().getId().equals(reporterId)) {
				throw reportNotFound();
			}
			repository.delete(ticket);
			return;
		}

		CompletedReportTicket completedTicket = completedRepository.findById(ticketId)
				.orElseThrow(() -> reportNotFound());
		if (!completedTicket.getReporter().getId().equals(reporterId)) {
			throw reportNotFound();
		}
		completedRepository.delete(completedTicket);
	}

	private static ReportResponse toResponse(ReportTicket ticket) {
		return new ReportResponse(
				ticket.getId(),
				ticket.getTargetType().name(),
				ticket.getTargetName(),
				ticket.getTargetPath(),
				ticket.getReason(),
				ticket.getDetails(),
				ticket.getStatus().name(),
				ticket.getReporter().getUsername(),
				ticket.getCreatedAt());
	}

	private static ReportResponse toResponse(CompletedReportTicket ticket) {
		return new ReportResponse(
				ticket.getId(),
				ticket.getTargetType().name(),
				ticket.getTargetName(),
				ticket.getTargetPath(),
				ticket.getReason(),
				ticket.getDetails(),
				ReportTicket.TicketStatus.RESOLVED.name(),
				ticket.getReporter().getUsername(),
				ticket.getCreatedAt());
	}

	private static ResponseStatusException reportNotFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found.");
	}

	public record ReportResponse(
			UUID id,
			String targetType,
			String targetName,
			String targetPath,
			String reason,
			String details,
			String status,
			String reporterUsername,
			Instant createdAt) {
	}
}
