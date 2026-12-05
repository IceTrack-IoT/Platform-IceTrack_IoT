package pe.edu.upc.ice.track.platform.device.domain.model.valueobjects;

/**
 * Where a remote command stands on its way to the board.
 */
public enum RemoteCommandStatus {

  /** Stored by the platform; the edge gateway has not collected it yet. */
  PENDING,

  /** Collected by the edge gateway, which has not reported the outcome yet. */
  DELIVERED,

  /** Applied by the edge gateway; the board receives it with the response to its next reading. */
  APPLIED,

  /** Refused by the edge gateway, for example a buzzer silenced while no excursion is open. */
  REJECTED,

  /** Neither collected nor answered in time: the gateway or its internet link is down. */
  EXPIRED;

  /** @return {@code true} once the command can no longer change */
  public boolean isFinal() {
    return this == APPLIED || this == REJECTED || this == EXPIRED;
  }
}
