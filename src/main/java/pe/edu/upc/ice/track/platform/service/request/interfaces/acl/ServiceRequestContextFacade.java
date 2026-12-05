package pe.edu.upc.ice.track.platform.service.request.interfaces.acl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.EquipmentId;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.OwnerId;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceRequestEngagement;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceRequestFilter;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceRequestId;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceStatus;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceType;
import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.TechnicianProfileId;
import pe.edu.upc.ice.track.platform.service.request.domain.repositories.EdgeGrantRepository;
import pe.edu.upc.ice.track.platform.service.request.domain.repositories.ReviewRepository;
import pe.edu.upc.ice.track.platform.service.request.domain.repositories.ServiceRequestRepository;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ACL facade that exposes Service Request and Feedback Management capabilities to other bounded
 * contexts.
 *
 * <p>This class is the published contract of the Anti-Corruption Layer of the
 * {@code service.request} context. Every parameter and return type is a primitive, a boxed
 * primitive, a {@link List} or {@link Optional} of them, an {@link Instant} or a value record of this
 * package such as {@link ActiveEdgeGrant} - no {@code ServiceRequest} or
 * {@code Review} aggregate, value object, repository or JPA entity appears in its signature.
 * Callers depend on this class alone and must never reach into
 * {@code service.request.domain.*}, {@code service.request.application.*} or
 * {@code service.request.infrastructure.*}. Consumed synchronously by Reporting, by Assets and
 * Monitoring to decide whether a technician may read a unit or a site, and by Monitoring to attribute
 * a maintenance window to the order in progress on its unit.</p>
 *
 * <p>Like {@code AssetContextFacade}, every method answers empty rather than throwing: a
 * {@code null} or non-positive identifier, or an incomplete or inverted window, is answered as
 * "nothing matches". Inputs are checked before any value object is built, because those value
 * objects reject a missing or non-positive identifier with an exception.</p>
 */
@Service
public class ServiceRequestContextFacade {

  /**
   * Statuses in which an assigned technician is still engaged with a request, and may therefore
   * read the unit and the site it was raised for. Mirrors {@link ServiceStatus#isActive()}.
   */
  private static final Set<ServiceStatus> ACTIVE_ASSIGNMENT_STATUSES =
      EnumSet.of(ServiceStatus.PENDING, ServiceStatus.ACCEPTED, ServiceStatus.IN_PROGRESS);

  /** Statuses in which a technician is committed to a request, having accepted it. */
  private static final Set<ServiceStatus> ONGOING_STATUSES =
      EnumSet.of(ServiceStatus.ACCEPTED, ServiceStatus.IN_PROGRESS);

  /**
   * Statuses in which a request makes its technician and its owner have worked together: still
   * assigned, or completed. A rejected or canceled request does not count.
   */
  private static final Set<ServiceStatus> WORKED_TOGETHER_STATUSES =
      EnumSet.of(ServiceStatus.PENDING, ServiceStatus.ACCEPTED, ServiceStatus.IN_PROGRESS, ServiceStatus.COMPLETED);

  private final ServiceRequestRepository serviceRequestRepository;
  private final ReviewRepository reviewRepository;
  private final EdgeGrantRepository edgeGrantRepository;

  /**
   * Constructor
   *
   * @param serviceRequestRepository the {@link ServiceRequestRepository} instance
   * @param reviewRepository         the {@link ReviewRepository} instance
   * @param edgeGrantRepository      the {@link EdgeGrantRepository} instance
   */
  public ServiceRequestContextFacade(
      ServiceRequestRepository serviceRequestRepository,
      ReviewRepository reviewRepository,
      EdgeGrantRepository edgeGrantRepository) {
    this.serviceRequestRepository = serviceRequestRepository;
    this.reviewRepository = reviewRepository;
    this.edgeGrantRepository = edgeGrantRepository;
  }

  /**
   * Returns the edge grants that currently open a unit's gateway: neither revoked nor expired.
   *
   * <p>Device Management includes them in the configuration the gateway polls. Only token digests
   * leave this context.</p>
   *
   * @param equipmentId identifier of the unit
   * @return the active grants, oldest first; empty for a missing or non-positive identifier
   */
  @Transactional(readOnly = true)
  public List<ActiveEdgeGrant> fetchActiveEdgeGrants(Long equipmentId) {
    if (!isValidIdentifier(equipmentId)) {
      return List.of();
    }
    return edgeGrantRepository.findActiveByEquipmentId(equipmentId, Instant.now()).stream()
        .map(grant -> new ActiveEdgeGrant(
            grant.getTokenDigest(), grant.getTechnicianProfileId(), grant.getServiceRequestId(), grant.getExpiresAt()))
        .toList();
  }

  /**
   * @param siteId identifier of the site the requests were raised for
   * @param from   inclusive start of the window, matched against the completion instant
   * @param to     inclusive end of the window
   * @return the distinct units of that site with at least one completed preventive maintenance
   *         request in the window; empty when none qualifies
   */
  @Transactional(readOnly = true)
  public List<Long> fetchEquipmentIdsWithCompletedPreventiveMaintenanceInRange(
      Long siteId, Instant from, Instant to) {
    if (siteId == null || !isValidWindow(from, to)) {
      return List.of();
    }
    return serviceRequestRepository
        .findEquipmentIdsCompletedBySiteIdAndTypeInRange(siteId, ServiceType.PREVENTIVE_MAINTENANCE, from, to)
        .stream()
        .map(EquipmentId::equipmentId)
        .toList();
  }

  /**
   * @param technicianProfileId identifier of the technician profile
   * @param from                inclusive start of the window, matched against the completion instant
   * @param to                  inclusive end of the window
   * @return how many requests the technician completed in the window; {@code 0} when none
   */
  @Transactional(readOnly = true)
  public long countCompletedServiceRequestsByTechnicianInRange(Long technicianProfileId, Instant from, Instant to) {
    if (!isValidIdentifier(technicianProfileId) || !isValidWindow(from, to)) {
      return 0L;
    }
    return serviceRequestRepository.countCompletedByTechnicianIdInRange(
        new TechnicianProfileId(technicianProfileId), from, to);
  }

  /**
   * Returns the technician's average review rating across their whole history.
   *
   * <p>A technician who has never been reviewed has no rating, which is not the same as a rating of
   * zero, so this answers {@code null} rather than {@code 0.0}.</p>
   *
   * @param technicianProfileId identifier of the technician profile
   * @return the average rating between 1 and 5, or {@code null} when the technician has no review
   */
  @Transactional(readOnly = true)
  public Double fetchAverageRatingByTechnician(Long technicianProfileId) {
    if (!isValidIdentifier(technicianProfileId)) {
      return null;
    }
    return reviewRepository.findAverageRatingByTechnicianId(new TechnicianProfileId(technicianProfileId))
        .orElse(null);
  }

  /**
   * Tells whether a technician currently holds an active assignment on a unit.
   *
   * <p>An assignment is active while the request is {@code PENDING} (already assigned),
   * {@code ACCEPTED} or {@code IN_PROGRESS}. Other contexts use this to scope what a technician may
   * read: a unit is visible to a technician only while that technician is working on it.</p>
   *
   * @param technicianProfileId identifier of the technician profile
   * @param equipmentId         identifier of the unit
   * @return {@code true} when such an assignment exists; {@code false} for any missing or
   *         non-positive identifier
   */
  @Transactional(readOnly = true)
  public boolean hasActiveAssignmentOnEquipment(Long technicianProfileId, Long equipmentId) {
    if (!isValidIdentifier(technicianProfileId) || !isValidIdentifier(equipmentId)) {
      return false;
    }
    return serviceRequestRepository.existsByEquipmentIdAndTechnicianIdAndStatusIn(
        new EquipmentId(equipmentId), new TechnicianProfileId(technicianProfileId), ACTIVE_ASSIGNMENT_STATUSES);
  }

  /**
   * Finds the request a technician is committed to on a unit: {@code ACCEPTED} or {@code IN_PROGRESS}.
   *
   * <p>Narrower than {@link #hasActiveAssignmentOnEquipment}: a request the technician was assigned but
   * has not accepted does not count. Assets uses it to decide whether a technician may propose a
   * threshold change, and to record the request the proposal was made under.</p>
   *
   * @param technicianProfileId identifier of the technician profile
   * @param equipmentId         identifier of the unit
   * @return the request in progress, else the newest accepted one; empty when there is none, or for a
   *         missing or non-positive identifier
   */
  @Transactional(readOnly = true)
  public Optional<Long> findOngoingServiceRequestId(Long technicianProfileId, Long equipmentId) {
    if (!isValidIdentifier(technicianProfileId) || !isValidIdentifier(equipmentId)) {
      return Optional.empty();
    }
    var ongoing = serviceRequestRepository.findByEquipmentIdAndTechnicianIdAndStatusIn(
        new EquipmentId(equipmentId), new TechnicianProfileId(technicianProfileId), ONGOING_STATUSES);
    return ongoing.stream()
        .filter(request -> request.getStatus() == ServiceStatus.IN_PROGRESS)
        .findFirst()
        .or(() -> ongoing.stream().findFirst())
        .map(request -> request.getId().serviceRequestId());
  }

  /**
   * Lists the technicians currently assigned to a unit: their request is {@code PENDING} (already
   * assigned), {@code ACCEPTED} or {@code IN_PROGRESS}.
   *
   * <p>Notifications uses it to warn them of a critical alert on the unit they are working on.</p>
   *
   * @param equipmentId identifier of the unit
   * @return the technician profile identifiers, in no particular order; empty for a missing or
   *         non-positive identifier
   */
  @Transactional(readOnly = true)
  public List<Long> fetchTechnicianIdsActiveOnEquipment(Long equipmentId) {
    if (!isValidIdentifier(equipmentId)) {
      return List.of();
    }
    return serviceRequestRepository
        .findTechnicianIdsByEquipmentIdAndStatusIn(new EquipmentId(equipmentId), ACTIVE_ASSIGNMENT_STATUSES)
        .stream()
        .map(TechnicianProfileId::technicianProfileId)
        .toList();
  }

  /**
   * Tells whether a technician currently holds an active assignment on some unit of a site.
   *
   * @param technicianProfileId identifier of the technician profile
   * @param siteId              identifier of the site
   * @return {@code true} when such an assignment exists; {@code false} for any missing or
   *         non-positive identifier
   */
  @Transactional(readOnly = true)
  public boolean hasActiveAssignmentAtSite(Long technicianProfileId, Long siteId) {
    if (!isValidIdentifier(technicianProfileId) || !isValidIdentifier(siteId)) {
      return false;
    }
    return serviceRequestRepository.existsBySiteIdAndTechnicianIdAndStatusIn(
        siteId, new TechnicianProfileId(technicianProfileId), ACTIVE_ASSIGNMENT_STATUSES);
  }

  /**
   * Tells whether an owner and a technician are currently working together on some request.
   *
   * <p>Profiles uses this to decide whether either side may see the other's contact details: only
   * while a request created by the owner is actively assigned to the technician.</p>
   *
   * @param ownerProfileId      identifier of the owner profile
   * @param technicianProfileId identifier of the technician profile
   * @return {@code true} when such a request exists; {@code false} for any missing or non-positive
   *         identifier
   */
  @Transactional(readOnly = true)
  public boolean hasActiveEngagementBetween(Long ownerProfileId, Long technicianProfileId) {
    if (!isValidIdentifier(ownerProfileId) || !isValidIdentifier(technicianProfileId)) {
      return false;
    }
    return serviceRequestRepository.existsByOwnerIdAndTechnicianIdAndStatusIn(
        new OwnerId(ownerProfileId), new TechnicianProfileId(technicianProfileId), ACTIVE_ASSIGNMENT_STATUSES);
  }

  /**
   * Tells whether an owner and a technician work or have worked together: a request of the owner is
   * actively assigned to the technician, or the technician completed one.
   *
   * <p>Profiles uses this to let a technician keep the contact details of an owner it served after
   * the order is over. A rejected or canceled request does not count.</p>
   *
   * @param ownerProfileId      identifier of the owner profile
   * @param technicianProfileId identifier of the technician profile
   * @return {@code true} when such a request exists; {@code false} for any missing or non-positive
   *         identifier
   */
  @Transactional(readOnly = true)
  public boolean hasWorkedTogether(Long ownerProfileId, Long technicianProfileId) {
    if (!isValidIdentifier(ownerProfileId) || !isValidIdentifier(technicianProfileId)) {
      return false;
    }
    return serviceRequestRepository.existsByOwnerIdAndTechnicianIdAndStatusIn(
        new OwnerId(ownerProfileId), new TechnicianProfileId(technicianProfileId), WORKED_TOGETHER_STATUSES);
  }

  /**
   * Summarizes, owner by owner, the work a technician did or is doing.
   *
   * <p>Profiles uses it for the owner directory a technician searches: the owners it worked with come
   * first, with how many requests, the latest one and the sites they were raised for. Only requests
   * actively assigned to the technician or completed by it count.</p>
   *
   * @param technicianProfileId identifier of the technician profile
   * @return one summary per owner, the most recently engaged first; empty for a missing or
   *         non-positive identifier or a technician that never worked for anyone
   */
  @Transactional(readOnly = true)
  public List<OwnerEngagement> fetchOwnerEngagementsOfTechnician(Long technicianProfileId) {
    if (!isValidIdentifier(technicianProfileId)) {
      return List.of();
    }
    var byOwner = serviceRequestRepository
        .findEngagementsByTechnicianIdAndStatusIn(
            new TechnicianProfileId(technicianProfileId), WORKED_TOGETHER_STATUSES)
        .stream()
        .collect(Collectors.groupingBy(engagement -> engagement.ownerId().ownerId()));
    return byOwner.entrySet().stream()
        .map(entry -> toOwnerEngagement(entry.getKey(), entry.getValue()))
        .sorted(Comparator.comparing(OwnerEngagement::lastServiceRequestAt).reversed()
            .thenComparing(OwnerEngagement::ownerProfileId))
        .toList();
  }

  /**
   * Lists the technicians that completed at least one request of an owner.
   *
   * <p>Profiles uses it to let an owner narrow the technician directory to those who already served
   * it.</p>
   *
   * @param ownerProfileId identifier of the owner profile
   * @return the technician profile identifiers, in no particular order; empty for a missing or
   *         non-positive identifier
   */
  @Transactional(readOnly = true)
  public List<Long> fetchTechnicianIdsThatCompletedForOwner(Long ownerProfileId) {
    if (!isValidIdentifier(ownerProfileId)) {
      return List.of();
    }
    return serviceRequestRepository
        .findTechnicianIdsByOwnerIdAndStatus(new OwnerId(ownerProfileId), ServiceStatus.COMPLETED)
        .stream()
        .map(TechnicianProfileId::technicianProfileId)
        .toList();
  }

  /**
   * Finds the request that was in progress on a unit at an instant.
   *
   * <p>Monitoring and Alerting uses it to attribute a maintenance window started with the gateway's
   * hardware button to the order a technician was working on. The request may have been completed
   * since: what counts is that its work had started and not yet finished at that instant.</p>
   *
   * @param equipmentId identifier of the unit
   * @param instant     the instant
   * @return the request and its technician, or empty when no work was in progress then, or for a
   *         missing or non-positive identifier or a missing instant
   */
  @Transactional(readOnly = true)
  public Optional<InProgressServiceRequest> findInProgressServiceRequestAt(Long equipmentId, Instant instant) {
    if (!isValidIdentifier(equipmentId) || instant == null) {
      return Optional.empty();
    }
    return serviceRequestRepository.findInProgressAt(new EquipmentId(equipmentId), instant)
        .filter(request -> request.getTechnicianId() != null)
        .map(request -> new InProgressServiceRequest(
            request.getId().serviceRequestId(), request.getTechnicianId().technicianProfileId()));
  }

  /**
   * Counts the requests an owner created, per status.
   *
   * <p>Monitoring and Alerting uses it for the owner dashboard. Every status is answered, in
   * lifecycle order, with a count of zero when no request holds it, so the caller reports the same
   * statuses whatever the owner has.</p>
   *
   * @param ownerProfileId identifier of the owner profile
   * @param siteId         restrict to the requests raised for a single site, may be {@code null}
   * @return one count per status; every count is zero for a missing or non-positive owner identifier
   */
  @Transactional(readOnly = true)
  public List<ServiceRequestStatusCount> countServiceRequestsByStatus(Long ownerProfileId, Long siteId) {
    var ownerId = isValidIdentifier(ownerProfileId) ? new OwnerId(ownerProfileId) : null;
    return Arrays.stream(ServiceStatus.values())
        .map(status -> new ServiceRequestStatusCount(
            status.name(),
            status.isActive(),
            ownerId == null ? 0L : serviceRequestRepository.countByOwnerIdAndStatus(ownerId, siteId, status)))
        .toList();
  }

  /**
   * Returns a request with its status history, its intervention and its review, whatever its owner
   * and status.
   *
   * <p>Reporting uses it to produce the service document of a completed request; it checks itself
   * that the request belongs to the caller and is {@code COMPLETED}.</p>
   *
   * @param serviceRequestId identifier of the request
   * @return the request, or empty for a missing or non-positive identifier or a request that does not
   *         exist
   */
  @Transactional(readOnly = true)
  public Optional<ServiceInterventionRecord> fetchServiceInterventionRecord(Long serviceRequestId) {
    if (!isValidIdentifier(serviceRequestId)) {
      return Optional.empty();
    }
    var id = new ServiceRequestId(serviceRequestId);
    return serviceRequestRepository.findById(id).map(request -> {
      var intervention = request.getIntervention();
      var review = reviewRepository.findByServiceRequestId(id).orElse(null);
      return new ServiceInterventionRecord(
          serviceRequestId,
          request.getOwnerId().ownerId(),
          request.getEquipmentId().equipmentId(),
          request.getSiteId().siteId(),
          request.getTechnicianId() == null ? null : request.getTechnicianId().technicianProfileId(),
          request.getType().name(),
          request.getPriority().name(),
          request.getStatus().name(),
          request.getDescription(),
          request.getCreatedAt(),
          request.getStartedAt(),
          request.getCompletedAt(),
          request.getHistory().stream()
              .map(transition -> new ServiceInterventionRecord.StatusChange(
                  transition.getFromStatus() == null ? null : transition.getFromStatus().name(),
                  transition.getToStatus().name(),
                  transition.getOccurredAt(),
                  transition.getReason()))
              .toList(),
          intervention == null ? null : new ServiceInterventionRecord.InterventionDetails(
              intervention.getDiagnosis(),
              intervention.getActionsTaken(),
              intervention.getSpareParts(),
              intervention.getPhotoEvidence(),
              intervention.getStartedAt(),
              intervention.getCompletedAt()),
          review == null ? null : new ServiceInterventionRecord.ReviewDetails(
              review.getRating().communication(),
              review.getRating().efficacy(),
              review.getRating().performance(),
              review.getRating().average(),
              review.getComment(),
              review.getCreatedAt()));
    });
  }

  private static OwnerEngagement toOwnerEngagement(Long ownerProfileId, List<ServiceRequestEngagement> engagements) {
    return new OwnerEngagement(
        ownerProfileId,
        engagements.size(),
        engagements.stream().map(ServiceRequestEngagement::requestedAt).max(Comparator.naturalOrder()).orElseThrow(),
        engagements.stream().anyMatch(engagement -> engagement.status().isActive()),
        engagements.stream().map(ServiceRequestEngagement::siteId).distinct().toList());
  }

  private static boolean isValidIdentifier(Long identifier) {
    return identifier != null && identifier > 0;
  }

  private static boolean isValidWindow(Instant from, Instant to) {
    return from != null && to != null && !from.isAfter(to);
  }

  /**
   * Lists one page of every request of the platform, newest first, for the administrator.
   *
   * @param statuses restrict to these status names; empty or {@code null} for every status, unknown names
   *                 are ignored
   * @param page     zero-based page index
   * @param size     requests per page
   * @return the page
   */
  @Transactional(readOnly = true)
  public PlatformServiceRequestPage fetchPlatformServiceRequests(Collection<String> statuses, int page, int size) {
    var wanted = statuses == null ? Set.<ServiceStatus>of() : statuses.stream()
        .flatMap(name -> Arrays.stream(ServiceStatus.values()).filter(status -> status.name().equals(name)))
        .collect(Collectors.toSet());
    var filter = new ServiceRequestFilter(wanted, null, null, Set.of(), Set.of(), null, null, null);
    var found = serviceRequestRepository.findPlatformPage(filter, page, size);
    return new PlatformServiceRequestPage(found.content().stream()
        .map(request -> new PlatformServiceRequest(
            request.getId().serviceRequestId(),
            request.getStatus().name(),
            request.getType().name(),
            request.getPriority().name(),
            request.getOwnerId().ownerId(),
            request.getTechnicianId() == null ? null : request.getTechnicianId().technicianProfileId(),
            request.getEquipmentId().equipmentId(),
            request.getCreatedAt()))
        .toList(), found.totalElements());
  }
}
