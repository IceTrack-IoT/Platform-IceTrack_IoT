package pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/** Resource of the counts that describe the whole platform. */
@Schema(
    name = "PlatformSummaryResponse",
    description = "Counts of the whole platform for the administrator",
    example = "{\"owners\": 12, \"technicians\": 8, \"suspended_accounts\": 1, \"sites\": 15, \"equipment\": 40, "
        + "\"equipment_online\": 37, \"equipment_by_status\": {\"ACTIVE\": 38, \"MAINTENANCE\": 2}, "
        + "\"paired_devices\": 39, \"active_alerts\": 3, \"critical_alerts\": 1, \"service_requests\": 120, "
        + "\"open_service_requests\": 6}")
public record PlatformSummaryResource(
    @Schema(description = "Owner accounts", example = "12") long owners,
    @Schema(description = "Technician accounts", example = "8") long technicians,
    @Schema(description = "Accounts the administrator suspended", example = "1") long suspendedAccounts,
    @Schema(description = "Sites", example = "15") long sites,
    @Schema(description = "Units", example = "40") long equipment,
    @Schema(description = "Units reporting", example = "37") long equipmentOnline,
    @Schema(description = "Units by status") Map<String, Long> equipmentByStatus,
    @Schema(description = "Boards paired with a unit", example = "39") long pairedDevices,
    @Schema(description = "OPEN or ACKNOWLEDGED alerts", example = "3") long activeAlerts,
    @Schema(description = "Active CRITICAL alerts", example = "1") long criticalAlerts,
    @Schema(description = "Requests", example = "120") long serviceRequests,
    @Schema(description = "PENDING, ACCEPTED or IN_PROGRESS requests", example = "6") long openServiceRequests) {
}
