package pe.edu.upc.ice.track.platform.device.domain.model.aggregates;

import lombok.Getter;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;
import pe.edu.upc.ice.track.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate root of a command given from the apps to the board of a unit, through the platform.
 *
 * <p>The apps never reach the edge gateway of a site directly: the technician or the owner may be
 * anywhere. The platform stores the command, the gateway collects it on its next poll, applies it
 * locally and reports the outcome, and the board receives it with the response to its next reading.</p>
 *
 * <p>Lifecycle ({@link RemoteCommandStatus}): {@code PENDING} until the gateway collects it,
 * {@code DELIVERED} until the gateway answers, then {@code APPLIED} or {@code REJECTED}. A command not
 * answered within {@link #ANSWER_TIMEOUT} of being given counts as {@code EXPIRED}: the gateway or its
 * internet link is down, and applying it late could surprise whoever gave it. A delivered command the
 * gateway has not answered is handed out again, and the gateway applies a command only once by its
 * {@code commandUid}.</p>
 */
@Getter
public class RemoteCommand extends AbstractDomainAggregateRoot<RemoteCommand> {

  /** How long a command waits for the gateway's answer before it expires. */
  public static final Duration ANSWER_TIMEOUT = Duration.ofMinutes(2);

  /** Longest outcome detail kept from the gateway. */
  public static final int MAX_DETAIL_LENGTH = 160;

  private final Long commandId;
  private final UUID commandUid;
  private final Long deviceId;
  private final Long equipmentId;
  private final RemoteCommandType type;
  private final Boolean active;
  private final RemoteCommandIssuer issuer;
  private final Long issuerProfileId;
  private final Long serviceRequestId;
  private final Instant requestedAt;
  private final Instant expiresAt;
  private RemoteCommandStatus status;
  private Instant deliveredAt;
  private Instant completedAt;
  private String detail;
  private DeviceSignalState resultingState;

  /**
   * Reconstitutes a stored command, or builds a new one through {@link #issue}.
   *
   * @throws IllegalArgumentException when a switched command has no {@code active}, or another one has
   *                                  it
   */
  public RemoteCommand(Long commandId, UUID commandUid, Long deviceId, Long equipmentId, RemoteCommandType type,
                       Boolean active, RemoteCommandIssuer issuer, Long issuerProfileId, Long serviceRequestId,
                       Instant requestedAt, Instant expiresAt, RemoteCommandStatus status, Instant deliveredAt,
                       Instant completedAt, String detail, DeviceSignalState resultingState) {
    this.commandId = commandId;
    this.commandUid = Objects.requireNonNull(commandUid, "commandUid must not be null");
    this.deviceId = Objects.requireNonNull(deviceId, "deviceId must not be null");
    this.equipmentId = Objects.requireNonNull(equipmentId, "equipmentId must not be null");
    this.type = Objects.requireNonNull(type, "type must not be null");
    if (type.isSwitched() != (active != null)) {
      throw new IllegalArgumentException(type.isSwitched()
          ? "Field 'active' is required for a %s command".formatted(type)
          : "Field 'active' does not apply to a %s command".formatted(type));
    }
    this.active = active;
    this.issuer = Objects.requireNonNull(issuer, "issuer must not be null");
    this.issuerProfileId = Objects.requireNonNull(issuerProfileId, "issuerProfileId must not be null");
    this.serviceRequestId = serviceRequestId;
    this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt must not be null");
    this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
    this.status = Objects.requireNonNull(status, "status must not be null");
    this.deliveredAt = deliveredAt;
    this.completedAt = completedAt;
    this.detail = detail;
    this.resultingState = resultingState;
  }

  /**
   * Gives a new command.
   *
   * @param deviceId         the board that receives it
   * @param equipmentId      the unit the board is paired with
   * @param type             what the board must do
   * @param active           on or off for a switched command; {@code null} otherwise
   * @param issuer           who gives it
   * @param issuerProfileId  the technician or owner profile that gives it
   * @param serviceRequestId the request a technician works under; {@code null} for the owner
   * @param now              when it is given
   * @return the pending command
   */
  public static RemoteCommand issue(Long deviceId, Long equipmentId, RemoteCommandType type, Boolean active,
                                    RemoteCommandIssuer issuer, Long issuerProfileId, Long serviceRequestId,
                                    Instant now) {
    return new RemoteCommand(null, UUID.randomUUID(), deviceId, equipmentId, type, active, issuer, issuerProfileId,
        serviceRequestId, now, now.plus(ANSWER_TIMEOUT), RemoteCommandStatus.PENDING, null, null, null, null);
  }

  /**
   * @param now the instant to judge at
   * @return the status at that instant: {@code EXPIRED} for an unanswered command past its deadline
   */
  public RemoteCommandStatus statusAt(Instant now) {
    return !status.isFinal() && !now.isBefore(expiresAt) ? RemoteCommandStatus.EXPIRED : status;
  }

  /**
   * @param now the instant to judge at
   * @return {@code true} while the gateway may still collect and answer the command
   */
  public boolean isOpenAt(Instant now) {
    return !statusAt(now).isFinal();
  }

  /**
   * Records that the gateway collected the command. Collecting it again keeps the first instant.
   *
   * @param now when the gateway collected it
   * @throws IllegalStateException when the command is no longer open
   */
  public void deliver(Instant now) {
    if (!isOpenAt(now)) {
      throw new IllegalStateException("Remote command is no longer open");
    }
    if (status == RemoteCommandStatus.PENDING) {
      status = RemoteCommandStatus.DELIVERED;
      deliveredAt = now;
    }
  }

  /**
   * Marks a command that was never answered as expired.
   *
   * @param now the instant past its deadline
   */
  public void expire(Instant now) {
    if (statusAt(now) == RemoteCommandStatus.EXPIRED && status != RemoteCommandStatus.EXPIRED) {
      status = RemoteCommandStatus.EXPIRED;
      completedAt = now;
    }
  }

  /**
   * Records the gateway's answer. The same answer sent again changes nothing, so a gateway that retries
   * after a lost response is answered as before.
   *
   * @param applied        {@code true} when the gateway applied the command
   * @param detail         why it was refused, or a note; may be {@code null}
   * @param resultingState what the board shows from its next reading on; may be {@code null}
   * @param now            when the answer arrived
   * @throws IllegalStateException when the command expired or already holds another answer
   */
  public void complete(boolean applied, String detail, DeviceSignalState resultingState, Instant now) {
    var outcome = applied ? RemoteCommandStatus.APPLIED : RemoteCommandStatus.REJECTED;
    if (status == outcome) {
      return;
    }
    if (status.isFinal()) {
      throw new IllegalStateException("Remote command is already " + status);
    }
    if (statusAt(now) == RemoteCommandStatus.EXPIRED) {
      throw new IllegalStateException("Remote command expired before the gateway answered");
    }
    if (deliveredAt == null) {
      deliveredAt = now;
    }
    this.status = outcome;
    this.completedAt = now;
    this.detail = trimmedDetail(detail);
    this.resultingState = resultingState;
  }

  private static String trimmedDetail(String detail) {
    if (detail == null || detail.isBlank()) {
      return null;
    }
    var text = detail.strip();
    return text.length() <= MAX_DETAIL_LENGTH ? text : text.substring(0, MAX_DETAIL_LENGTH);
  }
}
