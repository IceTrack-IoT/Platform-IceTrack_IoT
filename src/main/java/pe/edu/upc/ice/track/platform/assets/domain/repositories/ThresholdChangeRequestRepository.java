package pe.edu.upc.ice.track.platform.assets.domain.repositories;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestPage;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;

import java.util.Optional;
import java.util.Set;

/**
 * Repository port of the {@link ThresholdChangeRequest} aggregate.
 */
public interface ThresholdChangeRequestRepository {

  /**
   * Find a request by its identifier.
   *
   * @param id the request identifier
   * @return the request, or empty when none carries that identifier
   */
  Optional<ThresholdChangeRequest> findById(Long id);

  /**
   * Find the request waiting for a decision on a unit. A unit has at most one.
   *
   * @param equipmentId the unit identifier
   * @return the pending request, or empty when the unit has none
   */
  Optional<ThresholdChangeRequest> findPendingByEquipmentId(Long equipmentId);

  /**
   * Find one page of the requests made on the units of an owner, newest first.
   *
   * @param ownerId     the owner identifier; required
   * @param statuses    restrict to these statuses; empty restricts nothing
   * @param equipmentId restrict to one unit, may be {@code null}
   * @param page        zero-based page index
   * @param size        maximum number of requests the page may hold
   * @return the page, with the total count
   */
  ThresholdChangeRequestPage findPageByOwnerId(
      Long ownerId, Set<ThresholdChangeRequestStatus> statuses, Long equipmentId, int page, int size);

  /**
   * Find one page of the requests a technician made, newest first.
   *
   * @param technicianId the technician profile identifier; required
   * @param statuses     restrict to these statuses; empty restricts nothing
   * @param equipmentId  restrict to one unit, may be {@code null}
   * @param page         zero-based page index
   * @param size         maximum number of requests the page may hold
   * @return the page, with the total count
   */
  ThresholdChangeRequestPage findPageByTechnicianId(
      Long technicianId, Set<ThresholdChangeRequestStatus> statuses, Long equipmentId, int page, int size);

  /**
   * Persist a request, inserting it when it is new and updating it otherwise.
   *
   * <p>An update is version-checked: a request read before another transaction changed it is rejected
   * with an {@code OptimisticLockingFailureException}. A second pending request on a unit is rejected
   * with a {@code DataIntegrityViolationException}.</p>
   *
   * @param request the request to persist
   * @return the persisted request
   */
  ThresholdChangeRequest save(ThresholdChangeRequest request);
}
