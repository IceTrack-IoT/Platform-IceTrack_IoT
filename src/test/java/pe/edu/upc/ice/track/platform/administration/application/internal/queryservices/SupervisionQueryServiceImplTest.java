package pe.edu.upc.ice.track.platform.administration.application.internal.queryservices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.administration.application.internal.outboundservices.acl.ExternalPlatformServices;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedEquipment;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetPlatformSummaryQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedAlertsQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedEquipmentQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedServiceRequestsQuery;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.PlatformEquipment;
import pe.edu.upc.ice.track.platform.monitoring.interfaces.acl.ActiveAlertSummary;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.PlatformServiceRequest;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.PlatformServiceRequestPage;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupervisionQueryServiceImplTest {

  private static final Instant T0 = Instant.parse("2026-12-05T10:00:00Z");
  private static final PlatformEquipment COLD_ROOM = new PlatformEquipment(
      21L, "Cold Room", "COLD_ROOM", "ACTIVE", true, 7L, "Main Store", 3L, T0, 4.0, 2.0, 8.0);
  private static final PlatformEquipment FREEZER = new PlatformEquipment(
      22L, "Freezer", "FREEZER", "MAINTENANCE", false, 8L, "Annex", 4L, null, null, -20.0, -15.0);

  @Mock
  private ExternalPlatformServices platform;

  @InjectMocks
  private SupervisionQueryServiceImpl service;

  private void givenUnitsAndAlerts() {
    when(platform.fetchAllEquipment()).thenReturn(List.of(COLD_ROOM, FREEZER));
    when(platform.fetchActiveAlerts(anyCollection())).thenReturn(List.of(
        new ActiveAlertSummary(88L, 21L, "TEMPERATURE_EXCURSION", "CRITICAL", "OPEN", T0, 9.4),
        new ActiveAlertSummary(89L, 22L, "DEVICE_OFFLINE", "WARNING", "OPEN", T0.minusSeconds(60), null)));
  }

  @Test
  @DisplayName("handle(GetPlatformSummaryQuery) -> counts accounts, units, alerts and requests (AAA)")
  void summarizes() {
    // Arrange
    givenUnitsAndAlerts();
    when(platform.countAccounts()).thenReturn(Map.of("OWNER_ROLE", 2L, "TECHNICIAN_ROLE", 5L,
        ExternalPlatformServices.SUSPENDED, 1L));
    when(platform.countSites()).thenReturn(2L);
    when(platform.countPairedDevices(anyCollection())).thenReturn(1L);
    when(platform.fetchServiceRequests(eq(Set.of()), eq(0), eq(1)))
        .thenReturn(new PlatformServiceRequestPage(List.of(), 9));
    when(platform.fetchServiceRequests(eq(Set.of("PENDING", "ACCEPTED", "IN_PROGRESS")), eq(0), eq(1)))
        .thenReturn(new PlatformServiceRequestPage(List.of(), 3));

    // Act
    var summary = service.handle(new GetPlatformSummaryQuery());

    // Assert
    assertThat(summary.owners()).isEqualTo(2);
    assertThat(summary.technicians()).isEqualTo(5);
    assertThat(summary.suspendedAccounts()).isEqualTo(1);
    assertThat(summary.equipment()).isEqualTo(2);
    assertThat(summary.equipmentOnline()).isEqualTo(1);
    assertThat(summary.equipmentByStatus()).containsEntry("ACTIVE", 1L).containsEntry("MAINTENANCE", 1L);
    assertThat(summary.activeAlerts()).isEqualTo(2);
    assertThat(summary.criticalAlerts()).isEqualTo(1);
    assertThat(summary.serviceRequests()).isEqualTo(9);
    assertThat(summary.openServiceRequests()).isEqualTo(3);
  }

  @Test
  @DisplayName("handle(GetSupervisedEquipmentQuery) -> every unit by name with its owner and alerts; text narrows it (AAA)")
  void listsEquipment() {
    // Arrange
    givenUnitsAndAlerts();
    when(platform.fetchOwnerNames(anyCollection())).thenReturn(Map.of(3L, "Rosa Peña", 4L, "Luis Diaz"));

    // Act
    var all = service.handle(new GetSupervisedEquipmentQuery(null));
    var byOwner = service.handle(new GetSupervisedEquipmentQuery("rosa"));

    // Assert
    assertThat(all).extracting(SupervisedEquipment::name).containsExactly("Cold Room", "Freezer");
    assertThat(all.get(0).ownerName()).isEqualTo("Rosa Peña");
    assertThat(all.get(0).activeAlerts()).isEqualTo(1);
    assertThat(byOwner).extracting(SupervisedEquipment::equipmentId).containsExactly(21L);
  }

  @Test
  @DisplayName("handle(GetSupervisedAlertsQuery) -> active alerts with their unit, site and owner (AAA)")
  void listsAlerts() {
    // Arrange
    givenUnitsAndAlerts();
    when(platform.fetchOwnerNames(anyCollection())).thenReturn(Map.of(3L, "Rosa Peña"));

    // Act
    var alerts = service.handle(new GetSupervisedAlertsQuery());

    // Assert
    assertThat(alerts).hasSize(2);
    assertThat(alerts.get(0).equipmentName()).isEqualTo("Cold Room");
    assertThat(alerts.get(0).siteName()).isEqualTo("Main Store");
    assertThat(alerts.get(0).ownerName()).isEqualTo("Rosa Peña");
    assertThat(alerts.get(1).ownerName()).isNull();
  }

  @Test
  @DisplayName("handle(GetSupervisedServiceRequestsQuery) -> the page with unit, owner and technician names (AAA)")
  void listsServiceRequests() {
    // Arrange
    when(platform.fetchAllEquipment()).thenReturn(List.of(COLD_ROOM));
    when(platform.fetchServiceRequests(Set.of("PENDING"), 0, 20)).thenReturn(new PlatformServiceRequestPage(
        List.of(new PlatformServiceRequest(301L, "PENDING", "REPAIR", "HIGH", 3L, 9L, 21L, T0),
            new PlatformServiceRequest(302L, "PENDING", "REPAIR", "LOW", 3L, null, 21L, T0)), 2));
    when(platform.fetchOwnerNames(anyCollection())).thenReturn(Map.of(3L, "Rosa Peña"));
    when(platform.fetchTechnicianNames(anyCollection())).thenReturn(Map.of(9L, "Luis Diaz"));

    // Act
    var page = service.handle(new GetSupervisedServiceRequestsQuery(Set.of("PENDING"), 0, 20));

    // Assert
    assertThat(page.totalElements()).isEqualTo(2);
    assertThat(page.content().get(0).equipmentName()).isEqualTo("Cold Room");
    assertThat(page.content().get(0).technicianName()).isEqualTo("Luis Diaz");
    assertThat(page.content().get(1).technicianName()).isNull();
  }

  @Test
  @DisplayName("new GetSupervisedServiceRequestsQuery(invalid page) -> IllegalArgumentException (AAA)")
  void validatesThePage() {
    // Act & Assert
    assertThatThrownBy(() -> new GetSupervisedServiceRequestsQuery(Set.of(), -1, 20))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new GetSupervisedServiceRequestsQuery(Set.of(), 0, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
