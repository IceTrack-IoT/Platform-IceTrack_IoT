package pe.edu.upc.ice.track.platform.device.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.DeviceSignalStateResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.EdgeRemoteCommandResource;
import pe.edu.upc.ice.track.platform.device.interfaces.rest.resources.RemoteCommandResource;

import java.time.Instant;

/** Maps remote commands to the resources the apps and the edge gateways read. */
public final class RemoteCommandResourceFromEntityAssembler {

  private RemoteCommandResourceFromEntityAssembler() {
  }

  /**
   * @param command the command
   * @param now     the instant its status is judged at, so an unanswered command past its deadline reads
   *                EXPIRED
   * @return the resource the apps follow the command with
   */
  public static RemoteCommandResource toResourceFromEntity(RemoteCommand command, Instant now) {
    return new RemoteCommandResource(
        command.getCommandId(),
        command.getCommandUid(),
        command.getEquipmentId(),
        command.getDeviceId(),
        command.getType().name(),
        command.getActive(),
        command.getIssuer().name(),
        command.statusAt(now).name(),
        command.getRequestedAt(),
        command.getExpiresAt(),
        command.getDeliveredAt(),
        command.getCompletedAt(),
        command.getDetail(),
        toResourceFromState(command.getResultingState()));
  }

  /**
   * @param command an open command
   * @return the resource the edge gateway applies it from
   */
  public static EdgeRemoteCommandResource toEdgeResourceFromEntity(RemoteCommand command) {
    return new EdgeRemoteCommandResource(
        command.getCommandUid(),
        command.getType().name(),
        command.getActive(),
        command.getIssuer().name(),
        command.getRequestedAt(),
        command.getExpiresAt());
  }

  /**
   * @param resource the state the gateway reported; may be {@code null}
   * @return the domain state, or {@code null}
   */
  public static DeviceSignalState toStateFromResource(DeviceSignalStateResource resource) {
    return resource == null ? null : new DeviceSignalState(
        resource.alarmActive(), resource.buzzerMuted(), resource.maintenanceActive(),
        resource.maintenanceExpiresAt());
  }

  private static DeviceSignalStateResource toResourceFromState(DeviceSignalState state) {
    return state == null ? null : new DeviceSignalStateResource(
        state.alarmActive(), state.buzzerMuted(), state.maintenanceActive(), state.maintenanceExpiresAt());
  }
}
