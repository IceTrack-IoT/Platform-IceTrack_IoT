package pe.edu.upc.ice.track.platform.notifications.application.commandservices;

import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.BroadcastToTechniciansCommand;

/**
 * Pushes general notices, without personal data, to every technician's device.
 */
public interface TechnicianBroadcastCommandService {

  /** Topic every technician's device subscribes to once signed in. */
  String TECHNICIANS_TOPIC = "role_technician_role";

  /**
   * Handle Broadcast To Technicians Command.
   *
   * @param command the notice to push
   * @return {@code true} when the push provider accepted it
   */
  boolean handle(BroadcastToTechniciansCommand command);
}
