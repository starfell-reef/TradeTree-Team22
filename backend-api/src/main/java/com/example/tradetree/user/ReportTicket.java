package com.example.tradetree.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_tickets")
public class ReportTicket {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reporter_id", nullable = false)
	private UserProfile reporter;

	@Enumerated(EnumType.STRING)
	@Column(name = "target_type", nullable = false, length = 16)
	private TargetType targetType;

	@Column(name = "target_name", nullable = false, length = 160)
	private String targetName;

	@Column(name = "target_path", length = 32)
	private String targetPath;

	@Column(nullable = false, length = 32)
	private String reason;

	@Column(nullable = false, length = 1000)
	private String details;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private TicketStatus status = TicketStatus.PENDING;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected ReportTicket() {
	}

	public ReportTicket(
			UserProfile reporter,
			TargetType targetType,
			String targetName,
			String targetPath,
			String reason,
			String details) {
		this.reporter = reporter;
		this.targetType = targetType;
		this.targetName = targetName;
		this.targetPath = targetPath;
		this.reason = reason;
		this.details = details;
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public UserProfile getReporter() {
		return reporter;
	}

	public TargetType getTargetType() {
		return targetType;
	}

	public String getTargetName() {
		return targetName;
	}

	public String getTargetPath() {
		return targetPath;
	}

	public String getReason() {
		return reason;
	}

	public String getDetails() {
		return details;
	}

	public TicketStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void resolve() {
		status = TicketStatus.RESOLVED;
	}

	public enum TargetType {
		USER,
		LISTING
	}

	public enum TicketStatus {
		PENDING,
		RESOLVED
	}
}
