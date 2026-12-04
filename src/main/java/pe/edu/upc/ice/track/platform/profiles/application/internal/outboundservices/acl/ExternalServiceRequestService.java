package pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.OwnerEngagement;
import pe.edu.upc.ice.track.platform.service.request.interfaces.acl.ServiceRequestContextFacade;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Outbound service through which the {@code profiles} bounded context asks Service Request
 * Management whether an owner and a technician work or have worked together.
 *
 * <p>Contact details of a profile (email, phone) are personal data: an owner sees a technician's
 * only while one of its requests is actively assigned to the technician, and a technician keeps an
 * owner's once it worked for it. This is the only class in {@code profiles} that knows a
 * {@code service.request} context exists, and it talks to it exclusively through
 * {@link ServiceRequestContextFacade}.</p>
 */
@Service
public class ExternalServiceRequestService {

  private final ServiceRequestContextFacade serviceRequestContextFacade;

  public ExternalServiceRequestService(ServiceRequestContextFacade serviceRequestContextFacade) {
    this.serviceRequestContextFacade = serviceRequestContextFacade;
  }

  /**
   * @param ownerProfileId      identifier of the owner profile
   * @param technicianProfileId identifier of the technician profile
   * @return {@code true} while a request of that owner is actively assigned to that technician
   */
  public boolean hasActiveEngagementBetween(Long ownerProfileId, Long technicianProfileId) {
    return serviceRequestContextFacade.hasActiveEngagementBetween(ownerProfileId, technicianProfileId);
  }

  /**
   * @param ownerProfileId      identifier of the owner profile
   * @param technicianProfileId identifier of the technician profile
   * @return {@code true} while a request of that owner is actively assigned to that technician, or once
   *         the technician completed one
   */
  public boolean hasWorkedTogether(Long ownerProfileId, Long technicianProfileId) {
    return serviceRequestContextFacade.hasWorkedTogether(ownerProfileId, technicianProfileId);
  }

  /**
   * @param technicianProfileId identifier of the technician profile
   * @return the work the technician did or is doing, owner by owner, the most recently engaged first
   */
  public List<Engagement> fetchEngagementsOfTechnician(Long technicianProfileId) {
    return serviceRequestContextFacade.fetchOwnerEngagementsOfTechnician(technicianProfileId).stream()
        .map(ExternalServiceRequestService::toEngagement)
        .toList();
  }

  /**
   * @param ownerProfileId identifier of the owner profile
   * @return the technicians that completed at least one request of the owner
   */
  public Set<Long> fetchTechnicianIdsWhoServed(Long ownerProfileId) {
    return new HashSet<>(serviceRequestContextFacade.fetchTechnicianIdsThatCompletedForOwner(ownerProfileId));
  }

  private static Engagement toEngagement(OwnerEngagement engagement) {
    return new Engagement(
        engagement.ownerProfileId(),
        engagement.serviceRequestCount(),
        engagement.lastServiceRequestAt(),
        engagement.active(),
        engagement.siteIds());
  }

  /**
   * The work a technician did or is doing for one owner, as Profiles describes it.
   *
   * @param ownerProfileId       identifier of the owner profile
   * @param serviceRequestCount  how many of the owner's requests count
   * @param lastServiceRequestAt when the most recent of them was raised
   * @param active               whether one of them is still assigned to the technician
   * @param siteIds              the sites those requests were raised for
   */
  public record Engagement(
      Long ownerProfileId, long serviceRequestCount, Instant lastServiceRequestAt, boolean active, List<Long> siteIds) {
  }
}
