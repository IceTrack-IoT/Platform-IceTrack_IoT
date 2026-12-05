package pe.edu.upc.ice.track.platform.administration.application.internal.outboundservices.acl;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.AssetContextFacade;
import pe.edu.upc.ice.track.platform.assets.interfaces.acl.PlatformEquipment;
import pe.edu.upc.ice.track.platform.device.interfaces.acl.DeviceContextFacade;
import pe.edu.upc.ice.track.platform.iam.interfaces.acl.IamContextFacade;
import pe.edu.upc.ice.track.platform.monitoring.interfaces.acl.ActiveAlertSummary;
import pe.edu.upc.ice.track.platform.monitoring.interfaces.acl.MonitoringContextFacade;
import pe.edu.upc.ice.track.platform.profiles.interfaces.acl.ProfilesContextFacade;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.PlatformServiceRequestPage;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.ServiceRequestContextFacade;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Outbound service through which Administration reads the other contexts.
 *
 * <p>Administration owns no data: it is the administrator's read-only view of the whole platform, so it
 * only ever reaches the published facades of the contexts that own the accounts, profiles, units,
 * boards, alerts and requests. This is the only class of the context that knows them.</p>
 */
@Service
public class ExternalPlatformServices {

  private final IamContextFacade iamContextFacade;
  private final ProfilesContextFacade profilesContextFacade;
  private final AssetContextFacade assetContextFacade;
  private final DeviceContextFacade deviceContextFacade;
  private final MonitoringContextFacade monitoringContextFacade;
  private final ServiceRequestContextFacade serviceRequestContextFacade;

  public ExternalPlatformServices(
      IamContextFacade iamContextFacade,
      ProfilesContextFacade profilesContextFacade,
      AssetContextFacade assetContextFacade,
      DeviceContextFacade deviceContextFacade,
      MonitoringContextFacade monitoringContextFacade,
      ServiceRequestContextFacade serviceRequestContextFacade) {
    this.iamContextFacade = iamContextFacade;
    this.profilesContextFacade = profilesContextFacade;
    this.assetContextFacade = assetContextFacade;
    this.deviceContextFacade = deviceContextFacade;
    this.monitoringContextFacade = monitoringContextFacade;
    this.serviceRequestContextFacade = serviceRequestContextFacade;
  }

  /**
   * @return the number of accounts by role name, and of suspended accounts under {@link #SUSPENDED}
   */
  public Map<String, Long> countAccounts() {
    return iamContextFacade.countAccounts();
  }

  /** Key of {@link #countAccounts()} under which the suspended accounts are counted. */
  public static final String SUSPENDED = IamContextFacade.SUSPENDED_ACCOUNTS;

  /** @return how many sites the platform holds */
  public long countSites() {
    return assetContextFacade.countAllSites();
  }

  /** @return every unit of the platform, by identifier */
  public List<PlatformEquipment> fetchAllEquipment() {
    return assetContextFacade.fetchAllEquipment();
  }

  /**
   * @param equipmentIds the units
   * @return how many boards are paired with them
   */
  public long countPairedDevices(Collection<Long> equipmentIds) {
    return equipmentIds.isEmpty() ? 0L : deviceContextFacade.countLinkedDevices(equipmentIds).paired();
  }

  /**
   * @param equipmentIds the units
   * @return their OPEN or ACKNOWLEDGED alerts, most recently opened first
   */
  public List<ActiveAlertSummary> fetchActiveAlerts(Collection<Long> equipmentIds) {
    return monitoringContextFacade.fetchActiveAlerts(equipmentIds);
  }

  /**
   * @param statuses restrict to these statuses; empty for every status
   * @param page     zero-based page index
   * @param size     requests per page
   * @return one page of the platform's requests, newest first
   */
  public PlatformServiceRequestPage fetchServiceRequests(Collection<String> statuses, int page, int size) {
    return serviceRequestContextFacade.fetchPlatformServiceRequests(statuses, page, size);
  }

  /**
   * @param ownerIds owner profiles
   * @return their full names
   */
  public Map<Long, String> fetchOwnerNames(Collection<Long> ownerIds) {
    return profilesContextFacade.fetchOwnerFullNames(ownerIds);
  }

  /**
   * @param technicianIds technician profiles
   * @return their full names
   */
  public Map<Long, String> fetchTechnicianNames(Collection<Long> technicianIds) {
    return profilesContextFacade.fetchTechnicianFullNames(technicianIds);
  }
}
