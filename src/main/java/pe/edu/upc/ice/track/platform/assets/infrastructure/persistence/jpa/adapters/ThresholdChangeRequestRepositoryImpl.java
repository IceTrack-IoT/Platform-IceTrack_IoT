package pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.adapters;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestPage;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.ThresholdChangeRequestRepository;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.assemblers.ThresholdChangeRequestPersistenceAssembler;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.ThresholdChangeRequestPersistenceEntity;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.repositories.ThresholdChangeRequestPersistenceRepository;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.specifications.ThresholdChangeRequestPersistenceSpecifications;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Repository adapter that bridges the {@link ThresholdChangeRequestRepository} port with Spring Data
 * JPA.
 *
 * <p>It is also the event-publishing boundary: the event of a new request is raised on the rehydrated
 * copy once the insert assigned its identity, and the event of a resolution is dispatched right after
 * the row is written.</p>
 */
@Repository
public class ThresholdChangeRequestRepositoryImpl implements ThresholdChangeRequestRepository {

  private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("requestedAt"), Sort.Order.desc("id"));

  private final ThresholdChangeRequestPersistenceRepository persistenceRepository;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * Constructor
   *
   * @param persistenceRepository the Spring Data repository
   * @param eventPublisher        the Spring event publisher used to dispatch domain events
   */
  public ThresholdChangeRequestRepositoryImpl(
      ThresholdChangeRequestPersistenceRepository persistenceRepository,
      ApplicationEventPublisher eventPublisher) {
    this.persistenceRepository = persistenceRepository;
    this.eventPublisher = eventPublisher;
  }

  // inherited javadoc
  @Override
  public Optional<ThresholdChangeRequest> findById(Long id) {
    if (id == null) {
      return Optional.empty();
    }
    return persistenceRepository.findById(id)
        .map(ThresholdChangeRequestPersistenceAssembler::toDomainFromPersistence);
  }

  // inherited javadoc
  @Override
  public Optional<ThresholdChangeRequest> findPendingByEquipmentId(Long equipmentId) {
    if (equipmentId == null) {
      return Optional.empty();
    }
    return persistenceRepository.findByPendingEquipmentId(equipmentId)
        .map(ThresholdChangeRequestPersistenceAssembler::toDomainFromPersistence);
  }

  // inherited javadoc
  @Override
  public ThresholdChangeRequestPage findPageByOwnerId(
      Long ownerId, Set<ThresholdChangeRequestStatus> statuses, Long equipmentId, int page, int size) {
    return findPage(
        ThresholdChangeRequestPersistenceSpecifications.onEquipmentOwnedBy(ownerId),
        statuses, equipmentId, page, size);
  }

  // inherited javadoc
  @Override
  public ThresholdChangeRequestPage findPageByTechnicianId(
      Long technicianId, Set<ThresholdChangeRequestStatus> statuses, Long equipmentId, int page, int size) {
    return findPage(
        ThresholdChangeRequestPersistenceSpecifications.requestedBy(technicianId),
        statuses, equipmentId, page, size);
  }

  // inherited javadoc
  @Override
  @Transactional
  public ThresholdChangeRequest save(ThresholdChangeRequest request) {
    var isNew = request.getId() == null;
    // Flushed so that a second pending request of the unit, or a decision made on a stale copy, is
    // rejected here, inside the caller's transaction.
    var savedRequest = ThresholdChangeRequestPersistenceAssembler.toDomainFromPersistence(
        persistenceRepository.saveAndFlush(
            ThresholdChangeRequestPersistenceAssembler.toPersistenceFromDomain(request)));
    publishPendingEvents(request);
    if (isNew) {
      savedRequest.onRequested();
      publishPendingEvents(savedRequest);
    }
    return savedRequest;
  }

  private ThresholdChangeRequestPage findPage(
      Specification<ThresholdChangeRequestPersistenceEntity> scope, Set<ThresholdChangeRequestStatus> statuses,
      Long equipmentId, int page, int size) {
    var specification = scope.and(
        ThresholdChangeRequestPersistenceSpecifications.matching(statuses, equipmentId));
    // A page beyond what a JDBC offset can address is past the end, so it is answered empty.
    if ((long) page * size > Integer.MAX_VALUE) {
      return new ThresholdChangeRequestPage(List.of(), page, size, persistenceRepository.count(specification));
    }
    var slice = persistenceRepository.findAll(specification, PageRequest.of(page, size, NEWEST_FIRST));
    return new ThresholdChangeRequestPage(
        slice.getContent().stream()
            .map(ThresholdChangeRequestPersistenceAssembler::toDomainFromPersistence)
            .toList(),
        page, size, slice.getTotalElements());
  }

  private void publishPendingEvents(ThresholdChangeRequest request) {
    request.domainEvents().forEach(eventPublisher::publishEvent);
    request.clearDomainEvents();
  }
}
