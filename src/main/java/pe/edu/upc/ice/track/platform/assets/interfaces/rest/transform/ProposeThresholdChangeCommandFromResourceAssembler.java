package pe.edu.upc.ice.track.platform.assets.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ProposeThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ProposeThresholdChangeResource;

/**
 * Assembler that converts a {@link ProposeThresholdChangeResource} into a
 * {@link ProposeThresholdChangeCommand}.
 */
public final class ProposeThresholdChangeCommandFromResourceAssembler {

  private ProposeThresholdChangeCommandFromResourceAssembler() {
  }

  /**
   * Converts the proposal payload into its command representation.
   *
   * @param equipmentId identifier of the unit, taken from the request path
   * @param username    username of the authenticated caller
   * @param resource    the payload
   * @return the command
   */
  public static ProposeThresholdChangeCommand toCommandFromResource(
      Long equipmentId, String username, ProposeThresholdChangeResource resource) {
    return new ProposeThresholdChangeCommand(
        equipmentId, username, resource.minCelsius(), resource.maxCelsius(), resource.reason());
  }
}
