package com.example.tradetree.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

	static final String USER_ID_ATTRIBUTE = UserProfileController.class.getName() + ".userId";

	private final UserProfileService service;

	public UserProfileController(UserProfileService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UserProfileResponse create(@Valid @RequestBody CreateUserProfileRequest request) {
		UserProfile profile = service.create(
				request.username(), request.name(), request.email(), request.password());
		return new UserProfileResponse(profile.getId(), profile.getUsername(), profile.getEmail());
	}

	@PostMapping("/login")
	public UserProfileResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
		UserProfile profile = service.authenticate(request.username(), request.password());
		HttpSession existingSession = httpRequest.getSession(false);
		if (existingSession != null) {
			existingSession.invalidate();
		}
		httpRequest.getSession(true).setAttribute(USER_ID_ATTRIBUTE, profile.getId());
		return new UserProfileResponse(profile.getId(), profile.getUsername(), profile.getEmail());
	}

	@GetMapping("/session")
	public UserProfileResponse getSession(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		Object userId = session == null ? null : session.getAttribute(USER_ID_ATTRIBUTE);
		if (!(userId instanceof UUID id)) {
			throw new UserProfileAuthenticationException();
		}

		UserProfile profile = service.requireUser(id);
		return new UserProfileResponse(profile.getId(), profile.getUsername(), profile.getEmail());
	}

	public record CreateUserProfileRequest(
			@NotBlank
					@Size(min = 3, max = 30)
					@Pattern(regexp = "^[A-Za-z0-9_]+$", message = "Username may use letters, numbers, and underscores.")
					String username,
			@NotBlank @Size(max = 100) String name,
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 8, max = 128) String password) {
	}

	public record LoginRequest(
			@NotBlank @Size(max = 30) String username,
			@NotBlank @Size(max = 128) String password) {
	}

	public record UserProfileResponse(UUID id, String username, String email) {
	}
}
