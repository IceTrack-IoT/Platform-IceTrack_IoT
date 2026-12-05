package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;

/** REST representation of what a remote command asks the board to do. */
@Schema(
    name = "RemoteCommandType",
    description = "MAINTENANCE opens (active true) or closes (active false) a maintenance window; BUZZER_MUTE "
        + "silences (active true) or restores (active false) the buzzer of an open excursion, which the board "
        + "keeps showing; SIGNAL_TEST runs the colour and chirp sequence once and takes no active",
    example = "MAINTENANCE")
public enum RemoteCommandTypeResource {
  MAINTENANCE,
  BUZZER_MUTE,
  SIGNAL_TEST;

  public RemoteCommandType toDomain() {
    return RemoteCommandType.valueOf(name());
  }
}
