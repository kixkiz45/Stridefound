package edu.pace.laf.entities;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import edu.pace.laf.matching.ReportSide;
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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A lost or found item report posted by a user. The {@link #side} decides whether it is a lost or found
 * report and never changes after creation. Matching reads these fields through
 * {@code edu.pace.laf.matching.MatchableReport}.
 */
@Entity
@Table(name = "reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Report {

    /** Database-generated primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Whether this is a LOST or FOUND report; fixed once saved. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private ReportSide side;

    /** Current lifecycle state; defaults to {@link ReportStatus#ACTIVE}. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ReportStatus status = ReportStatus.ACTIVE;

    /** Short name of the item, such as "Black wallet". */
    @Column(nullable = false)
    private String itemName;

    /** Item category, such as "Wallet"; compared during matching. */
    @Column(nullable = false)
    private String category;

    /** Main color of the item; compared during matching. */
    @Column(nullable = false)
    private String color;

    /** Free-text description of the item (up to 1000 characters). */
    @Column(nullable = false, length = 1000)
    private String description;

    /** Date lost for LOST reports, date found for FOUND reports. */
    @Column(nullable = false)
    private LocalDate eventDate;

    /** Campus where the item was lost or found. */
    @Column(nullable = false)
    private String campus;

    /** Specific place on the campus, such as "Library". */
    @Column(nullable = false)
    private String place;

    /** How to collect a found item (up to 500 characters); only set on FOUND reports. */
    @Column(length = 500)
    private String pickupInstructions;

    /** True if the reporter agreed to share their university email; only meaningful on FOUND reports. */
    @Column(nullable = false)
    @Builder.Default
    private boolean shareEmail = false;

    /** The user who posted the report; fixed once saved. Loaded lazily. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    private User owner;

    // Keep the first resolved time. Older reports may not have one.
    private Instant resolvedAt;

    /** Why an admin removed this report; only set when the status is REMOVED. */
    @Column(length = 500)
    private String removalReason;

    /** The admin who removed this report; never sent to the report's author. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "removed_by_id")
    private User removedBy;

    /** When an admin removed this report. */
    private Instant removedAt;

    /** When the report was created; set automatically. */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** When the report was last modified; updated automatically. */
    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
