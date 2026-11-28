package pe.edu.upc.ice.track.platform.assets.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ChangeCalibrationOffsetCommand;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ChangeCalibrationOffsetResource;
import pe.edu.upc.ice.track.platform.shared.interfaces.rest.transform.IfMatchHeaderAssembler;

/**
 * Assembler building a {@link ChangeCalibrationOffsetCommand} from its inbound REST resource.
 */
public class ChangeCalibrationOffsetCommandFromResourceAssembler {

  private ChangeCalibrationOffsetCommandFromResourceAssembler() {
  }

  /**
   * Builds the command.
   *
   * @param equipmentId the unit from the path
   * @param username    the authenticated owner
   * @param resource    the request body
   * @param ifMatch     the If-Match header, or {@code null}
   * @return the command
   */
  public static ChangeCalibrationOffsetCommand toCommandFromResource(
      Long equipmentId, String username, ChangeCalibrationOffsetResource resource, String ifMatch) {
    return new ChangeCalibrationOffsetCommand(
        equipmentId, username, resource.calibrationOffsetCelsius(), IfMatchHeaderAssembler.toExpectedVersion(ifMatch));
  }
}
