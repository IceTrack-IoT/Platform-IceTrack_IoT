package pe.edu.upc.ice.track.platform.device.domain.model.valueobjects;

/**
 * What a remote command asks the board of a unit to do.
 *
 * <p>The edge gateway of the unit collects the command from the platform and applies it exactly like a
 * command given on its local network, so the board receives it with the response to its next reading.</p>
 */
public enum RemoteCommandType {

  /** Opens ({@code active = true}) or closes ({@code active = false}) a maintenance window from the app. */
  MAINTENANCE(true),

  /**
   * Silences ({@code active = true}) or restores ({@code active = false}) the buzzer of an open
   * excursion. The board keeps showing the excursion; only the sound stops.
   */
  BUZZER_MUTE(true),

  /** Runs the colour and chirp sequence of the status strip and the buzzer once. */
  SIGNAL_TEST(false);

  private final boolean switched;

  RemoteCommandType(boolean switched) {
    this.switched = switched;
  }

  /** @return {@code true} when the command turns something on or off and so requires {@code active} */
  public boolean isSwitched() {
    return switched;
  }
}
