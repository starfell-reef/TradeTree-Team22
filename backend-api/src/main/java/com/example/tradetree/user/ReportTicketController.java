package com.example.tradetree.user;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportTicketController {

	private final UserProfileService userProfileService;
	private final ReportTicketService reportTicketService;

	public ReportTicketController(
			UserProfileService userProfileService, ReportTicketService reportTicketService) {
		this.userProfileService = userProfileService;
		this.reportTicketService = reportTicketService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ReportTicketService.ReportResponse create(
			@Valid @RequestBody CreateReportRequest request,
			HttpServletRequest httpRequest) {
		UUID reporterId = requireReporterId(httpRequest);
		return reportTicketService.create(
				reporterId,
				request.targetType(),
				request.targetName(),
				request.reason(),
				request.details());
	}

	@GetMapping("/mine")
	public List<ReportTicketService.ReportResponse> findMine(HttpServletRequest request) {
		return reportTicketService.findMine(requireReporterId(request));
	}

	private UUID requireReporterId(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		Object userId = session == null ? null : session.getAttribute(UserProfileController.USER_ID_ATTRIBUTE);
		if (!(userId instanceof UUID id)) {
			throw new UserProfileAuthenticationException();
		}
		userProfileService.requireUser(id);
		return id;
	}

	public record CreateReportRequest(
			@NotBlank @Pattern(regexp = "(?i)USER|LISTING") String targetType,
			@NotBlank @Size(max = 160) String targetName,
			@NotBlank @Pattern(regexp = "harassment|scam|inappropriate-content|prohibited-item|spam|other")
					String reason,
			@NotBlank @Size(max = 1000) String details) {
	}
}
