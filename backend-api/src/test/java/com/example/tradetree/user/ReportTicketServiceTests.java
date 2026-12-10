package com.example.tradetree.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ReportTicketServiceTests {

	private ReportTicketRepository repository;
	private CompletedReportTicketRepository completedRepository;
	private UserProfileService userProfileService;
	private ReportTicketService service;

	@BeforeEach
	void setUp() {
		repository = org.mockito.Mockito.mock(ReportTicketRepository.class);
		completedRepository = org.mockito.Mockito.mock(CompletedReportTicketRepository.class);
		userProfileService = org.mockito.Mockito.mock(UserProfileService.class);
		service = new ReportTicketService(repository, completedRepository, userProfileService);
	}

	@Test
	void resolvingTicketMovesItToCompletedStorage() {
		UUID ticketId = UUID.randomUUID();
		UUID reporterId = UUID.randomUUID();
		Instant createdAt = Instant.parse("2026-01-02T03:04:05Z");
		UserProfile reporter = org.mockito.Mockito.mock(UserProfile.class);
		ReportTicket ticket = org.mockito.Mockito.mock(ReportTicket.class);
		when(repository.findById(ticketId)).thenReturn(Optional.of(ticket));
		when(ticket.getId()).thenReturn(ticketId);
		when(ticket.getReporter()).thenReturn(reporter);
		when(ticket.getTargetType()).thenReturn(ReportTicket.TargetType.LISTING);
		when(ticket.getTargetName()).thenReturn("item");
		when(ticket.getTargetPath()).thenReturn("listing.html");
		when(ticket.getReason()).thenReturn("spam");
		when(ticket.getDetails()).thenReturn("details");
		when(ticket.getCreatedAt()).thenReturn(createdAt);
		when(reporter.getId()).thenReturn(reporterId);
		when(reporter.getUsername()).thenReturn("alice");
		when(completedRepository.save(any(CompletedReportTicket.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		ReportTicketService.ReportResponse response = service.resolve(ticketId);

		ArgumentCaptor<CompletedReportTicket> archivedTicket =
				ArgumentCaptor.forClass(CompletedReportTicket.class);
		verify(completedRepository).save(archivedTicket.capture());
		verify(repository).delete(ticket);
		assertEquals(ticketId, archivedTicket.getValue().getId());
		assertEquals(reporterId, archivedTicket.getValue().getReporter().getId());
		assertEquals("listing.html", archivedTicket.getValue().getTargetPath());
		assertEquals("RESOLVED", response.status());
		assertEquals("listing.html", response.targetPath());
		assertEquals(createdAt, response.createdAt());
	}

	@Test
	void createStoresTheMatchingInternalTargetPage() {
		UUID reporterId = UUID.randomUUID();
		UserProfile reporter = org.mockito.Mockito.mock(UserProfile.class);
		when(userProfileService.requireUser(reporterId)).thenReturn(reporter);
		when(reporter.getUsername()).thenReturn("alice");
		when(repository.save(any(ReportTicket.class))).thenAnswer(invocation -> invocation.getArgument(0));

		ReportTicketService.ReportResponse response =
				service.create(reporterId, "LISTING", "item", "listing.html", "spam", "details");

		ArgumentCaptor<ReportTicket> savedTicket = ArgumentCaptor.forClass(ReportTicket.class);
		verify(repository).save(savedTicket.capture());
		assertEquals("listing.html", savedTicket.getValue().getTargetPath());
		assertEquals("listing.html", response.targetPath());
	}

	@Test
	void createRejectsTargetPageThatDoesNotMatchTheReportedType() {
		UUID reporterId = UUID.randomUUID();

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> service.create(reporterId, "LISTING", "item", "profile.html", "spam", "details"));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(repository, never()).save(any(ReportTicket.class));
	}

	@Test
	void createInfersTargetPageForOlderClientsWithoutTargetPath() {
		UUID reporterId = UUID.randomUUID();
		UserProfile reporter = org.mockito.Mockito.mock(UserProfile.class);
		when(userProfileService.requireUser(reporterId)).thenReturn(reporter);
		when(reporter.getUsername()).thenReturn("alice");
		when(repository.save(any(ReportTicket.class))).thenAnswer(invocation -> invocation.getArgument(0));

		ReportTicketService.ReportResponse response =
				service.create(reporterId, "USER", "alice", null, "spam", "details");

		assertEquals("profile.html", response.targetPath());
	}

	@Test
	void reporterCanDeleteTheirOwnArchivedTicket() {
		UUID ticketId = UUID.randomUUID();
		UUID reporterId = UUID.randomUUID();
		UserProfile reporter = org.mockito.Mockito.mock(UserProfile.class);
		CompletedReportTicket ticket = org.mockito.Mockito.mock(CompletedReportTicket.class);
		when(repository.findById(ticketId)).thenReturn(Optional.empty());
		when(completedRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
		when(ticket.getReporter()).thenReturn(reporter);
		when(reporter.getId()).thenReturn(reporterId);

		service.delete(ticketId, reporterId);

		verify(completedRepository).delete(ticket);
	}

	@Test
	void reporterCannotDeleteAnotherUsersTicket() {
		UUID ticketId = UUID.randomUUID();
		UUID reporterId = UUID.randomUUID();
		UserProfile owner = org.mockito.Mockito.mock(UserProfile.class);
		ReportTicket ticket = org.mockito.Mockito.mock(ReportTicket.class);
		when(repository.findById(ticketId)).thenReturn(Optional.of(ticket));
		when(ticket.getReporter()).thenReturn(owner);
		when(owner.getId()).thenReturn(UUID.randomUUID());

		ResponseStatusException exception =
				assertThrows(ResponseStatusException.class, () -> service.delete(ticketId, reporterId));

		assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
		verify(repository, never()).delete(any(ReportTicket.class));
		verify(completedRepository, never()).delete(any(CompletedReportTicket.class));
	}
}
