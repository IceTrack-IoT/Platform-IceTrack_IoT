package pe.edu.upc.ice.track.platform.administration.application.internal.queryservices;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.administration.application.internal.outboundservices.acl.ExternalPlatformServices;
import pe.edu.upc.ice.track.platform.administration.application.queryservices.SupervisionQueryService;
import pe.edu.upc.ice.track.platform.administration.application.results.PlatformSummary;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedAlert;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedEquipment;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedServiceRequest;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedServiceRequestPage;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetPlatformSummaryQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedAlertsQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedEquipmentQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedServiceRequestsQuery;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.PlatformEquipment;
import pe.edu.upc.ice.track.platform.monitoring.interfaces.acl.ActiveAlertSummary;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link SupervisionQueryService}.
 *
 * <p>Every read joins the contexts in memory: the units, then their alerts, owners and technicians by
 * identifier. That is enough while the platform counts its units in thousands.</p>
 */
@Service
public class SupervisionQueryServiceImpl implements SupervisionQueryService {

  private static final Set<String> OPEN_REQUEST_STATUSES = Set.of("PENDING", "ACCEPTED", "IN_PROGRESS");

  private final ExternalPlatformServices platform;

  public SupervisionQueryServiceImpl(ExternalPlatformServices platform) {
    this.platform = platform;
  }

  // inherited javadoc
  @Override
  public PlatformSummary handle(GetPlatformSummaryQuery query) {
    var accounts = platform.countAccounts();
    var equipment = platform.fetchAllEquipment();
    var equipmentIds = equipment.stream().map(PlatformEquipment::equipmentId).toList();
    var alerts = platform.fetchActiveAlerts(equipmentIds);
    var byStatus = equipment.stream()
        .filter(unit -> unit.status() != null)
        .collect(Collectors.groupingBy(PlatformEquipment::status, TreeMap::new, Collectors.counting()));
    return new PlatformSummary(
        accounts.getOrDefault("OWNER_ROLE", 0L),
        accounts.getOrDefault("TECHNICIAN_ROLE", 0L),
        accounts.getOrDefault(ExternalPlatformServices.SUSPENDED, 0L),
        platform.countSites(),
        equipment.size(),
        equipment.stream().filter(PlatformEquipment::online).count(),
        Map.copyOf(byStatus),
        platform.countPairedDevices(equipmentIds),
        alerts.size(),
        alerts.stream().filter(alert -> "CRITICAL".equals(alert.severity())).count(),
        platform.fetchServiceRequests(Set.of(), 0, 1).totalElements(),
        platform.fetchServiceRequests(OPEN_REQUEST_STATUSES, 0, 1).totalElements());
  }

  // inherited javadoc
  @Override
  public List<SupervisedEquipment> handle(GetSupervisedEquipmentQuery query) {
    var equipment = platform.fetchAllEquipment();
    var alertsByUnit = platform.fetchActiveAlerts(equipment.stream().map(PlatformEquipment::equipmentId).toList())
        .stream()
        .collect(Collectors.groupingBy(ActiveAlertSummary::equipmentId, Collectors.counting()));
    var owners = platform.fetchOwnerNames(equipment.stream().map(PlatformEquipment::ownerId)
        .filter(Objects::nonNull).distinct().toList());
    var search = query.search() == null ? "" : query.search().strip().toLowerCase(Locale.ROOT);
    return equipment.stream()
        .map(unit -> new SupervisedEquipment(unit.equipmentId(), unit.name(), unit.type(), unit.status(),
            unit.online(), unit.siteId(), unit.siteName(), unit.ownerId(), owners.get(unit.ownerId()),
            unit.lastReadingAt(), unit.lastKnownTemperature(), unit.minCelsius(), unit.maxCelsius(),
            alertsByUnit.getOrDefault(unit.equipmentId(), 0L)))
        .filter(unit -> search.isEmpty() || contains(unit.name(), search) || contains(unit.siteName(), search)
            || contains(unit.ownerName(), search))
        .sorted(Comparator.comparing(SupervisedEquipment::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
        .toList();
  }

  // inherited javadoc
  @Override
  public List<SupervisedAlert> handle(GetSupervisedAlertsQuery query) {
    var units = platform.fetchAllEquipment().stream()
        .collect(Collectors.toMap(PlatformEquipment::equipmentId, Function.identity()));
    var owners = platform.fetchOwnerNames(units.values().stream().map(PlatformEquipment::ownerId)
        .filter(Objects::nonNull).distinct().toList());
    return platform.fetchActiveAlerts(units.keySet()).stream()
        .map(alert -> {
          var unit = units.get(alert.equipmentId());
          return new SupervisedAlert(alert.alertId(), alert.equipmentId(), unit == null ? null : unit.name(),
              unit == null ? null : unit.siteName(), unit == null ? null : owners.get(unit.ownerId()),
              alert.type(), alert.severity(), alert.status(), alert.openedAt(), alert.temperature());
        })
        .toList();
  }

  // inherited javadoc
  @Override
  public SupervisedServiceRequestPage handle(GetSupervisedServiceRequestsQuery query) {
    var page = platform.fetchServiceRequests(query.statuses(), query.page(), query.size());
    var unitNames = platform.fetchAllEquipment().stream()
        .collect(Collectors.toMap(PlatformEquipment::equipmentId, PlatformEquipment::name, (first, second) -> first));
    var owners = platform.fetchOwnerNames(page.content().stream().map(request -> request.ownerId())
        .filter(Objects::nonNull).distinct().toList());
    var technicians = platform.fetchTechnicianNames(page.content().stream()
        .map(request -> request.technicianProfileId()).filter(Objects::nonNull).distinct().toList());
    var content = page.content().stream()
        .map(request -> new SupervisedServiceRequest(request.serviceRequestId(), request.status(), request.type(),
            request.priority(), request.equipmentId(), unitNames.get(request.equipmentId()),
            owners.get(request.ownerId()),
            request.technicianProfileId() == null ? null : technicians.get(request.technicianProfileId()),
            request.createdAt()))
        .toList();
    return new SupervisedServiceRequestPage(content, query.page(), query.size(), page.totalElements());
  }

  private static boolean contains(String value, String search) {
    return value != null && value.toLowerCase(Locale.ROOT).contains(search);
  }
}
