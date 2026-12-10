package com.example.tradetree.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

class ReportTicketControllerTests {

	private UserProfileService userProfileService;
	private ReportTicketService reportTicketService;

	@BeforeEach
	void setUp() {
		userProfileService = org.mockito.Mockito.mock(UserProfileService.class);
		reportTicketService = org.mockito.Mockito.mock(ReportTicketService.class);
	}

	@Test
	void reportsRequireAnAuthenticatedUserSession() {
		ReportTicketController controller = new ReportTicketController(userProfileService, reportTicketService);

		assertThrows(
				UserProfileAuthenticationException.class,
				() -> controller.findMine(new MockHttpServletRequest()));
	}

	@Test
	void userLoginCreatesTheSessionUsedByReportEndpoints() {
		UUID userId = UUID.randomUUID();
		UserProfile profile = org.mockito.Mockito.mock(UserProfile.class);
		when(profile.getId()).thenReturn(userId);
		when(profile.getUsername()).thenReturn("alice");
		when(profile.getEmail()).thenReturn("alice@example.com");
		when(userProfileService.authenticate("alice", "password")).thenReturn(profile);
		MockHttpServletRequest request = new MockHttpServletRequest();

		new UserProfileController(userProfileService).login(
				new UserProfileController.LoginRequest("alice", "password"), request);

		assertEquals(userId, request.getSession(false).getAttribute(UserProfileController.USER_ID_ATTRIBUTE));
	}

	@Test
	void userSessionEndpointReturnsTheSignedInUsername() {
		UUID userId = UUID.randomUUID();
		UserProfile profile = org.mockito.Mockito.mock(UserProfile.class);
		when(profile.getId()).thenReturn(userId);
		when(profile.getUsername()).thenReturn("alice");
		when(profile.getEmail()).thenReturn("alice@example.com");
		when(userProfileService.requireUser(userId)).thenReturn(profile);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(UserProfileController.USER_ID_ATTRIBUTE, userId);
		request.setSession(session);

		UserProfileController.UserProfileResponse response =
				new UserProfileController(userProfileService).getSession(request);

		assertEquals("alice", response.username());
	}

	@Test
	void adminSessionCanCreateAndViewOwnReports() {
		UUID adminId = UUID.randomUUID();
		UserProfile admin = org.mockito.Mockito.mock(UserProfile.class);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(AdminSessionController.ADMIN_ID_ATTRIBUTE, adminId);
		request.setSession(session);
		ReportTicketService.ReportResponse report = new ReportTicketService.ReportResponse(
				UUID.randomUUID(), "LISTING", "item", "listing.html", "spam", "details", "PENDING", "admin", null);
		when(userProfileService.requireAdmin(adminId)).thenReturn(admin);
		when(reportTicketService.create(adminId, "LISTING", "item", "listing.html", "spam", "details"))
				.thenReturn(report);
		when(reportTicketService.findMine(adminId)).thenReturn(List.of(report));
		ReportTicketController controller = new ReportTicketController(userProfileService, reportTicketService);

		assertEquals(
				report,
				controller.create(
						new ReportTicketController.CreateReportRequest(
								"LISTING", "item", "listing.html", "spam", "details"),
						request));
		assertEquals(List.of(report), controller.findMine(request));
		verify(userProfileService, org.mockito.Mockito.times(2)).requireAdmin(adminId);
		verify(reportTicketService).findMine(adminId);
	}

	@Test
	void myReportsAreScopedToTheAuthenticatedUserId() {
		UUID reporterId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(UserProfileController.USER_ID_ATTRIBUTE, reporterId);
		request.setSession(session);
		when(reportTicketService.findMine(reporterId)).thenReturn(List.of());
		ReportTicketController controller = new ReportTicketController(userProfileService, reportTicketService);

		assertTrue(controller.findMine(request).isEmpty());
		verify(userProfileService).requireUser(reporterId);
		verify(reportTicketService).findMine(reporterId);
	}

	@Test
	void checkingAdminSessionDoesNotInvalidateRegularUserSession() {
		UUID userId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(UserProfileController.USER_ID_ATTRIBUTE, userId);
		request.setSession(session);

		assertThrows(
				UserProfileAuthenticationException.class,
				() -> new AdminSessionController(userProfileService).getSession(request));

		assertEquals(userId, session.getAttribute(UserProfileController.USER_ID_ATTRIBUTE));
	}

	@Test
	void regularUserSessionCannotAccessAllAdminTickets() {
		UUID userId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(UserProfileController.USER_ID_ATTRIBUTE, userId);
		request.setSession(session);
		AdminReportTicketController controller =
				new AdminReportTicketController(userProfileService, reportTicketService);

		assertThrows(UserProfileAuthenticationException.class, () -> controller.findAll(request));
	}

	@Test
	void adminSessionCanAccessAllTickets() {
		UUID adminId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(AdminSessionController.ADMIN_ID_ATTRIBUTE, adminId);
		request.setSession(session);
		when(reportTicketService.findAll()).thenReturn(List.of());
		AdminReportTicketController controller =
				new AdminReportTicketController(userProfileService, reportTicketService);

		assertTrue(controller.findAll(request).isEmpty());
		verify(userProfileService).requireAdmin(adminId);
		verify(reportTicketService).findAll();
	}
}
