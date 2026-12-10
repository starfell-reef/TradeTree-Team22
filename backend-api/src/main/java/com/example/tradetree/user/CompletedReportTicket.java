package com.example.tradetree.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "completed_report_tickets")
public class CompletedReportTicket {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reporter_id", nullable = false)
	private UserProfile reporter;

	@Enumerated(EnumType.STRING)
	@Column(name = "target_type", nullable = false, length = 16)
	private ReportTicket.TargetType targetType;

	@Column(name = "target_name", nullable = false, length = 160)
	private String targetName;

	@Column(name = "target_path", length = 32)
	private String targetPath;

	@Column(nullable = false, length = 32)
	private String reason;

	@Column(nullable = false, length = 1000)
	private String details;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "resolved_at", nullable = false, updatable = false)
	private Instant resolvedAt;

	protected CompletedReportTicket() {
	}

	public CompletedReportTicket(ReportTicket ticket, Instant resolvedAt) {
		this.id = ticket.getId();
		this.reporter = ticket.getReporter();
		this.targetType = ticket.getTargetType();
		this.targetName = ticket.getTargetName();
		this.targetPath = ticket.getTargetPath();
		this.reason = ticket.getReason();
		this.details = ticket.getDetails();
		this.createdAt = ticket.getCreatedAt();
		this.resolvedAt = resolvedAt;
	}

	public UUID getId() {
		return id;
	}

	public UserProfile getReporter() {
		return reporter;
	}

	public ReportTicket.TargetType getTargetType() {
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

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getResolvedAt() {
		return resolvedAt;
	}
}
