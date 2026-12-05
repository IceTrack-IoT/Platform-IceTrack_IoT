package pe.edu.upc.ice.track.platform.administration.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.administration.application.results.PlatformSummary;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedAlert;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedEquipment;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedServiceRequestPage;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.PagedSupervisedServiceRequestResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.PlatformSummaryResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.SupervisedAlertResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.SupervisedEquipmentResource;
import pe.edu.upc.ice.track.platform.administration.interfaces.rest.resources.SupervisedServiceRequestResource;

/** Maps the administrator's view of the platform to its resources. */
public final class SupervisionResourceAssembler {

  private SupervisionResourceAssembler() {
  }

  public static PlatformSummaryResource toResourceFromResult(PlatformSummary summary) {
    return new PlatformSummaryResource(summary.owners(), summary.technicians(), summary.suspendedAccounts(),
        summary.sites(), summary.equipment(), summary.equipmentOnline(), summary.equipmentByStatus(),
        summary.pairedDevices(), summary.activeAlerts(), summary.criticalAlerts(), summary.serviceRequests(),
        summary.openServiceRequests());
  }

  public static SupervisedEquipmentResource toResourceFromResult(SupervisedEquipment unit) {
    return new SupervisedEquipmentResource(unit.equipmentId(), unit.name(), unit.type(), unit.status(), unit.online(),
        unit.siteId(), unit.siteName(), unit.ownerId(), unit.ownerName(), unit.lastReadingAt(),
        unit.lastKnownTemperature(), unit.minCelsius(), unit.maxCelsius(), unit.activeAlerts());
  }

  public static SupervisedAlertResource toResourceFromResult(SupervisedAlert alert) {
    return new SupervisedAlertResource(alert.alertId(), alert.equipmentId(), alert.equipmentName(), alert.siteName(),
        alert.ownerName(), alert.type(), alert.severity(), alert.status(), alert.openedAt(), alert.temperature());
  }

  public static PagedSupervisedServiceRequestResource toResourceFromResult(SupervisedServiceRequestPage page) {
    var totalPages = Math.max(1, (int) Math.ceil((double) page.totalElements() / page.size()));
    return new PagedSupervisedServiceRequestResource(
        page.content().stream()
            .map(request -> new SupervisedServiceRequestResource(request.serviceRequestId(), request.status(),
                request.type(), request.priority(), request.equipmentId(), request.equipmentName(),
                request.ownerName(), request.technicianName(), request.createdAt()))
            .toList(),
        page.page(), page.size(), page.totalElements(), totalPages);
  }
}
