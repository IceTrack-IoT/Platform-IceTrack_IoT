package pe.edu.upc.ice.track.platform.administration.application.results;

import java.util.Map;

/**
 * The counts that describe the whole platform.
 *
 * @param owners              owner accounts
 * @param technicians         technician accounts
 * @param suspendedAccounts   accounts the administrator suspended
 * @param sites               sites
 * @param equipment           units
 * @param equipmentOnline     units reporting
 * @param equipmentByStatus   units by status, such as ACTIVE or MAINTENANCE
 * @param pairedDevices       boards paired with a unit
 * @param activeAlerts        OPEN or ACKNOWLEDGED alerts
 * @param criticalAlerts      active CRITICAL alerts
 * @param serviceRequests     requests
 * @param openServiceRequests PENDING, ACCEPTED or IN_PROGRESS requests
 */
public record PlatformSummary(
    long owners,
    long technicians,
    long suspendedAccounts,
    long sites,
    long equipment,
    long equipmentOnline,
    Map<String, Long> equipmentByStatus,
    long pairedDevices,
    long activeAlerts,
    long criticalAlerts,
    long serviceRequests,
    long openServiceRequests) {
}
