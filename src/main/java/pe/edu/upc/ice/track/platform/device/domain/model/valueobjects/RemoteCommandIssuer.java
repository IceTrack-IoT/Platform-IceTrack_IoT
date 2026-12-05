package pe.edu.upc.ice.track.platform.device.domain.model.valueobjects;

/**
 * Who issued a remote command.
 *
 * <p>A technician may issue every command while working on the unit under an accepted or in-progress
 * service request. The owner of the unit may only silence or restore the buzzer.</p>
 */
public enum RemoteCommandIssuer {
  TECHNICIAN,
  OWNER;

  /**
   * @param type the command
   * @return {@code true} when this issuer may give it
   */
  public boolean mayIssue(RemoteCommandType type) {
    return this == TECHNICIAN || type == RemoteCommandType.BUZZER_MUTE;
  }
}
