package com.example.tradetree.user;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportTicketController {

	private final UserProfileService userProfileService;
	private final ReportTicketService reportTicketService;

	public AdminReportTicketController(
			UserProfileService userProfileService, ReportTicketService reportTicketService) {
		this.userProfileService = userProfileService;
		this.reportTicketService = reportTicketService;
	}

	@GetMapping
	public List<ReportTicketService.ReportResponse> findAll(HttpServletRequest request) {
		requireAdmin(request);
		return reportTicketService.findAll();
	}

	@PostMapping("/{ticketId}/resolve")
	public ReportTicketService.ReportResponse resolve(
			@PathVariable UUID ticketId, HttpServletRequest request) {
		requireAdmin(request);
		return reportTicketService.resolve(ticketId);
	}

	private void requireAdmin(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		Object adminId = session == null ? null : session.getAttribute(AdminSessionController.ADMIN_ID_ATTRIBUTE);
		if (!(adminId instanceof UUID id)) {
			throw new UserProfileAuthenticationException();
		}
		userProfileService.requireAdmin(id);
	}
}
