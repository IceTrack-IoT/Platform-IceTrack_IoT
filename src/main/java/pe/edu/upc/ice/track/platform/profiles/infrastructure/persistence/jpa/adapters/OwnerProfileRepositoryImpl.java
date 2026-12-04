package pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.adapters;

import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.events.OwnerCreatedEvent;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.ProfileSlice;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.OwnerProfileRepository;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.assemblers.OwnerProfilePersistenceAssembler;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.OwnerProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.repositories.OwnerProfilePersistenceRepository;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.UserId;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

/**
 * Repository adapter that bridges the owner profile repository port with Spring Data JPA.
 *
 * <p>Also acts as the event-publishing boundary: after a brand-new {@link OwnerProfile} is
 * persisted (and its identity is therefore available), an {@link OwnerCreatedEvent} is dispatched
 * via Spring's {@link ApplicationEventPublisher}.</p>
 *
 * <p>The directory is searched in the database, matching the profile's normalized
 * {@code search_text} with {@code LIKE}.</p>
 */
@Repository
public class OwnerProfileRepositoryImpl implements OwnerProfileRepository {

  private final OwnerProfilePersistenceRepository ownerProfilePersistenceRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final EntityManager entityManager;

  public OwnerProfileRepositoryImpl(
      OwnerProfilePersistenceRepository ownerProfilePersistenceRepository,
      ApplicationEventPublisher eventPublisher,
      EntityManager entityManager) {
    this.ownerProfilePersistenceRepository = ownerProfilePersistenceRepository;
    this.eventPublisher = eventPublisher;
    this.entityManager = entityManager;
  }

  @Override
  public Optional<OwnerProfile> findById(Long userProfileId) {
    if (userProfileId == null) return Optional.empty();
    return ownerProfilePersistenceRepository.findById(userProfileId)
        .map(OwnerProfilePersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public Optional<OwnerProfile> findByUserId(UserId userId) {
    if (userId == null || userId.userId() == null) return Optional.empty();
    return ownerProfilePersistenceRepository.findByUserId(userId.userId())
        .map(OwnerProfilePersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public List<OwnerProfile> findAll() {
    return ownerProfilePersistenceRepository.findAll().stream()
        .map(OwnerProfilePersistenceAssembler::toDomainFromPersistence)
        .toList();
  }

  @Override
  public List<OwnerProfile> findByIds(Collection<Long> userProfileIds) {
    if (userProfileIds == null || userProfileIds.isEmpty()) return List.of();
    return ownerProfilePersistenceRepository.findAllById(userProfileIds).stream()
        .map(OwnerProfilePersistenceAssembler::toDomainFromPersistence)
        .toList();
  }

  @Override
  public ProfileSlice<OwnerProfile> findDirectoryPage(
      SearchTerm search, Collection<Long> excludedIds, long offset, int limit) {
    var where = new StringBuilder(" where 1 = 1");
    var parameters = new HashMap<String, Object>();
    if (search != null) {
      where.append(" and o.searchText like :pattern escape '").append(LikePatterns.ESCAPE).append("'");
      parameters.put("pattern", LikePatterns.containing(search));
    }
    if (excludedIds != null && !excludedIds.isEmpty()) {
      where.append(" and o.id not in :excluded");
      parameters.put("excluded", excludedIds);
    }
    var from = " from OwnerProfilePersistenceEntity o";
    var count = entityManager.createQuery("select count(o)" + from + where, Long.class);
    parameters.forEach(count::setParameter);
    long total = count.getSingleResult();
    if (limit <= 0 || offset >= total) {
      return new ProfileSlice<>(List.of(), total);
    }
    var query = entityManager.createQuery(
        "select o" + from + where + " order by o.searchText, o.id", OwnerProfilePersistenceEntity.class);
    parameters.forEach(query::setParameter);
    var content = query.setFirstResult((int) offset).setMaxResults(limit).getResultList().stream()
        .map(OwnerProfilePersistenceAssembler::toDomainFromPersistence)
        .toList();
    return new ProfileSlice<>(content, total);
  }

  @Override
  public OwnerProfile save(OwnerProfile owner) {
    boolean isNew = owner.getUserProfileId() == null;
    // Flushed at once so the answered copy carries the version the write produced, which is what the
    // owner sends back in If-Match next.
    var savedEntity = ownerProfilePersistenceRepository.saveAndFlush(
        OwnerProfilePersistenceAssembler.toPersistenceFromDomain(owner));
    var savedOwner = OwnerProfilePersistenceAssembler.toDomainFromPersistence(savedEntity);
    if (isNew) {
      savedOwner.onCreated();
      savedOwner.domainEvents().forEach(eventPublisher::publishEvent);
      savedOwner.clearDomainEvents();
    }
    return savedOwner;
  }
}
