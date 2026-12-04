package pe.edu.upc.ice.track.platform.assets.domain.model.aggregates;

import lombok.Getter;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestResolvedEvent;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestedEvent;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.TemperatureThreshold;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Threshold change request aggregate root of the {@code assets} bounded context.
 *
 * <p>A technician's proposal to replace the temperature band of a unit it is working on. Proposing
 * changes nothing on the unit: the band in force and its edge configuration version only move when the
 * owner approves the request.</p>
 *
 * <p>A separate aggregate from {@link Equipment}, referenced by identifier: the request outlives the
 * service request it was made under and keeps the band that was in force when it was made, so the owner
 * can compare both and the history stays readable after the unit changes again.</p>
 *
 * <p><strong>Failures.</strong> {@link IllegalArgumentException} when a value is invalid,
 * {@link IllegalStateException} when the request was already resolved.</p>
 */
@Getter
public class ThresholdChangeRequest extends AbstractDomainAggregateRoot<ThresholdChangeRequest> {

  /** Fewest characters the technician's reason may hold. */
  public static final int MIN_REASON_LENGTH = 10;

  /** Most characters either reason may hold, matching the column width. */
  public static final int MAX_REASON_LENGTH = 500;

  private final Long id;
  private final Long equipmentId;
  private final Long technicianId;
  private final Long serviceRequestId;

  /** The band in force on the unit when the request was made. */
  private final TemperatureThreshold previousThreshold;
  private final TemperatureThreshold proposedThreshold;
  private final String reason;
  private ThresholdChangeRequestStatus status;
  private final Instant requestedAt;

  /** When the request left {@code PENDING}; {@code null} while it is pending. */
  private Instant resolvedAt;

  /** Why the owner rejected the request; {@code null} in any other status. */
  private String rejectionReason;

  /** Optimistic concurrency token assigned by persistence, {@code null} until first saved. */
  private final Long version;

  /**
   * Reconstitutes a request, typically from persistence.
   *
   * <p>New requests must be created through {@link #propose}.</p>
   *
   * @param id                the persistence identity, or {@code null} for a request not yet persisted
   * @param equipmentId       the unit; required
   * @param technicianId      the technician profile that made the proposal; required
   * @param serviceRequestId  the service request the technician was working on; required
   * @param previousThreshold the band in force when the request was made; required
   * @param proposedThreshold the proposed band; required
   * @param reason            why the technician proposes it; required
   * @param status            the status; required
   * @param requestedAt       when the request was made; required
   * @param resolvedAt        when the request was resolved, or {@code null}
   * @param rejectionReason   why the owner rejected it, or {@code null}
   * @param version           the optimistic concurrency token, or {@code null}
   * @throws IllegalArgumentException when a required value is missing
   */
  public ThresholdChangeRequest(
      Long id, Long equipmentId, Long technicianId, Long serviceRequestId,
      TemperatureThreshold previousThreshold, TemperatureThreshold proposedThreshold, String reason,
      ThresholdChangeRequestStatus status, Instant requestedAt, Instant resolvedAt, String rejectionReason,
      Long version) {
    this.id = id;
    this.equipmentId = requireValue(equipmentId, "equipmentId");
    this.technicianId = requireValue(technicianId, "technicianId");
    this.serviceRequestId = requireValue(serviceRequestId, "serviceRequestId");
    this.previousThreshold = requireValue(previousThreshold, "previousThreshold");
    this.proposedThreshold = requireValue(proposedThreshold, "proposedThreshold");
    this.reason = requireValue(reason, "reason");
    this.status = requireValue(status, "status");
    this.requestedAt = requireValue(requestedAt, "requestedAt");
    this.resolvedAt = resolvedAt;
    this.rejectionReason = rejectionReason;
    this.version = version;
  }

  /**
   * Proposes a new band for a unit.
   *
   * @param equipment         the unit; required
   * @param technicianId      the technician profile making the proposal; required
   * @param serviceRequestId  the service request the technician is working on; required
   * @param proposedThreshold the proposed band; required and different from the one in force
   * @param reason            why, between {@value #MIN_REASON_LENGTH} and {@value #MAX_REASON_LENGTH}
   *                          characters once trimmed
   * @param now               the current instant; required
   * @return the new pending request, not yet persisted
   * @throws IllegalArgumentException when a value is missing or invalid
   */
  public static ThresholdChangeRequest propose(
      Equipment equipment, Long technicianId, Long serviceRequestId, TemperatureThreshold proposedThreshold,
      String reason, Instant now) {
    requireValue(equipment, "equipment");
    requireValue(now, "requestedAt");
    if (equipment.getTemperatureThreshold().equals(proposedThreshold)) {
      throw new IllegalArgumentException("the proposed threshold must differ from the current one");
    }
    var trimmedReason = reason == null ? "" : reason.strip();
    if (trimmedReason.length() < MIN_REASON_LENGTH || trimmedReason.length() > MAX_REASON_LENGTH) {
      throw new IllegalArgumentException(
          "reason must be between %d and %d characters".formatted(MIN_REASON_LENGTH, MAX_REASON_LENGTH));
    }
    return new ThresholdChangeRequest(
        null, equipment.getEquipmentId(), technicianId, serviceRequestId, equipment.getTemperatureThreshold(),
        proposedThreshold, trimmedReason, ThresholdChangeRequestStatus.PENDING,
        now.truncatedTo(ChronoUnit.MICROS), null, null, null);
  }

  /**
   * Records the owner's approval. Applying the band to the unit is up to the caller, in the same
   * transaction.
   *
   * @param now the current instant; required
   * @throws IllegalStateException when the request is not pending
   */
  public void approve(Instant now) {
    resolve(ThresholdChangeRequestStatus.APPROVED, null, now);
  }

  /**
   * Records the owner's rejection.
   *
   * @param rejectionReason why; required, at most {@value #MAX_REASON_LENGTH} characters once trimmed
   * @param now             the current instant; required
   * @throws IllegalArgumentException when the reason is missing or too long
   * @throws IllegalStateException    when the request is not pending
   */
  public void reject(String rejectionReason, Instant now) {
    if (rejectionReason == null || rejectionReason.isBlank()) {
      throw new IllegalArgumentException("reason must not be blank");
    }
    var trimmedReason = rejectionReason.strip();
    if (trimmedReason.length() > MAX_REASON_LENGTH) {
      throw new IllegalArgumentException("reason must not exceed %d characters".formatted(MAX_REASON_LENGTH));
    }
    resolve(ThresholdChangeRequestStatus.REJECTED, trimmedReason, now);
  }

  /**
   * Records that the technician withdrew the request.
   *
   * @param now the current instant; required
   * @throws IllegalStateException when the request is not pending
   */
  public void cancel(Instant now) {
    resolve(ThresholdChangeRequestStatus.CANCELED, null, now);
  }

  /**
   * Records that the owner changed the threshold of the unit directly, leaving this request without
   * purpose.
   *
   * @param now the current instant; required
   * @throws IllegalStateException when the request is not pending
   */
  public void supersede(Instant now) {
    resolve(ThresholdChangeRequestStatus.SUPERSEDED, null, now);
  }

  /**
   * @return {@code true} while the request waits for a decision
   */
  public boolean isPending() {
    return status == ThresholdChangeRequestStatus.PENDING;
  }

  /**
   * Tells whether a technician made this request.
   *
   * @param candidate the technician profile to test
   * @return {@code true} when the identifiers match
   */
  public boolean wasRequestedBy(Long candidate) {
    return technicianId.equals(candidate);
  }

  /**
   * Signals that this request has just been made and persisted.
   *
   * <p>Called by the repository adapter once the persistence identity is available, since the event
   * carries it.</p>
   *
   * @throws IllegalStateException when the request has no identity yet
   */
  public void onRequested() {
    if (id == null) {
      throw new IllegalStateException("A threshold change request must be persisted before it is announced");
    }
    registerDomainEvent(ThresholdChangeRequestedEvent.from(this));
  }

  private void resolve(ThresholdChangeRequestStatus outcome, String rejectionReason, Instant now) {
    requireValue(now, "resolvedAt");
    if (!isPending()) {
      throw new IllegalStateException(
          "Only a pending threshold change request can be resolved; its status is %s".formatted(status));
    }
    this.status = outcome;
    this.rejectionReason = rejectionReason;
    this.resolvedAt = now.truncatedTo(ChronoUnit.MICROS);
    registerDomainEvent(ThresholdChangeRequestResolvedEvent.from(this));
  }

  private static <T> T requireValue(T value, String field) {
    if (value == null) {
      throw new IllegalArgumentException("Threshold change request %s must not be null".formatted(field));
    }
    return value;
  }
}
