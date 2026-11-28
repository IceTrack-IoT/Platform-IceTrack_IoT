package pe.edu.upc.ice.track.platform.monitoring.interfaces.events;

import java.time.Instant;

/**
 * Published when an edge gateway rejects a hardware button press because the unit already used its
 * daily allowance of button maintenance windows. Lets Notifications tell the owner about the
 * repeated use.
 *
 * @param equipmentId the unit whose button was pressed
 * @param occurredAt  when the gateway rejected the press, by its clock
 */
public record MaintenanceButtonLimitReachedIntegrationEvent(Long equipmentId, Instant occurredAt) {
}
