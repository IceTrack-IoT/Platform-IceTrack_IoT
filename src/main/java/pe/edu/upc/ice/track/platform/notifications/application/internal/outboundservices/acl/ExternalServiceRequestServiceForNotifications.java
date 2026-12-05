package pe.edu.upc.ice.track.platform.notifications.application.internal.outboundservices.acl;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.ServiceRequestContextFacade;

import java.util.List;

/**
 * Outbound service (Anti-Corruption Layer) through which the notifications application layer asks
 * Service Request Management which technicians are working on a unit, to warn them of its critical
 * alerts.
 *
 * <p>This is the only class in {@code notifications} that queries the {@code service.request}
 * context, and it does so exclusively through {@link ServiceRequestContextFacade}.</p>
 */
@Service
public class ExternalServiceRequestServiceForNotifications {

  private final ServiceRequestContextFacade serviceRequestContextFacade;

  public ExternalServiceRequestServiceForNotifications(ServiceRequestContextFacade serviceRequestContextFacade) {
    this.serviceRequestContextFacade = serviceRequestContextFacade;
  }

  /**
   * @param equipmentId identifier of the unit
   * @return the technician profiles with a request on the unit still assigned to them
   *         ({@code PENDING}, {@code ACCEPTED} or {@code IN_PROGRESS}); empty when there is none
   */
  public List<Long> fetchTechniciansWorkingOn(Long equipmentId) {
    return serviceRequestContextFacade.fetchTechnicianIdsActiveOnEquipment(equipmentId);
  }
}
