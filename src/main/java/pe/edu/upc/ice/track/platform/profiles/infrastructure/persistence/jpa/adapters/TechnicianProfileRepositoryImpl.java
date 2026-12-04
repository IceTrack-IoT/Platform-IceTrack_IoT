package pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.adapters;

import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.TechnicianProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.events.TechnicianCreatedEvent;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.ProfileSlice;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.TechnicianDirectoryCriteria;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.TechnicianProfileRepository;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.assemblers.TechnicianProfilePersistenceAssembler;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.TechnicianProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.repositories.TechnicianProfilePersistenceRepository;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.UserId;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Repository adapter that bridges the technician profile repository port with Spring Data JPA.
 *
 * <p>Also acts as the event-publishing boundary: after a brand-new {@link TechnicianProfile} is
 * persisted (and its identity is therefore available), a {@link TechnicianCreatedEvent} is
 * dispatched via Spring's {@link ApplicationEventPublisher}.</p>
 *
 * <p>The directory is searched in the database: the profile's normalized {@code search_text} is
 * matched with {@code LIKE}, and the metrics projection is joined by identifier - the two read models
 * hold no association - to filter and order by rating or completed services.</p>
 */
@Repository
public class TechnicianProfileRepositoryImpl implements TechnicianProfileRepository {

  private static final String DIRECTORY_FROM = " from TechnicianProfilePersistenceEntity t"
      + " left join TechnicianMetricsProjectionPersistenceEntity m on m.technicianProfileId = t.id";

  private final TechnicianProfilePersistenceRepository technicianProfilePersistenceRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final EntityManager entityManager;

  public TechnicianProfileRepositoryImpl(
      TechnicianProfilePersistenceRepository technicianProfilePersistenceRepository,
      ApplicationEventPublisher eventPublisher,
      EntityManager entityManager) {
    this.technicianProfilePersistenceRepository = technicianProfilePersistenceRepository;
    this.eventPublisher = eventPublisher;
    this.entityManager = entityManager;
  }

  @Override
  public Optional<TechnicianProfile> findById(Long userProfileId) {
    if (userProfileId == null) return Optional.empty();
    return technicianProfilePersistenceRepository.findById(userProfileId)
        .map(TechnicianProfilePersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public Optional<TechnicianProfile> findByUserId(UserId userId) {
    if (userId == null || userId.userId() == null) return Optional.empty();
    return technicianProfilePersistenceRepository.findByUserId(userId.userId())
        .map(TechnicianProfilePersistenceAssembler::toDomainFromPersistence);
  }

  @Override
  public List<TechnicianProfile> findAll() {
    return technicianProfilePersistenceRepository.findAll().stream()
        .map(TechnicianProfilePersistenceAssembler::toDomainFromPersistence)
        .toList();
  }

  @Override
  public ProfileSlice<TechnicianProfile> findDirectoryPage(TechnicianDirectoryCriteria criteria, long offset, int limit) {
    if (criteria.onlyTechnicianIds() != null && criteria.onlyTechnicianIds().isEmpty()) {
      return new ProfileSlice<>(List.of(), 0);
    }
    var where = new StringBuilder(" where 1 = 1");
    var parameters = new HashMap<String, Object>();
    if (criteria.search() != null) {
      where.append(" and t.searchText like :pattern escape '").append(LikePatterns.ESCAPE).append("'");
      parameters.put("pattern", LikePatterns.containing(criteria.search()));
    }
    if (criteria.speciality() != null) {
      where.append(" and lower(t.speciality) = :speciality");
      parameters.put("speciality", criteria.speciality().toLowerCase(Locale.ROOT));
    }
    if (criteria.minRating() != null) {
      // A technician not rated yet has no rating to compare, so a rating bound leaves it out.
      where.append(" and m.averageRating >= :minRating");
      parameters.put("minRating", criteria.minRating());
    }
    if (criteria.onlyTechnicianIds() != null) {
      where.append(" and t.id in :ids");
      parameters.put("ids", criteria.onlyTechnicianIds());
    }
    var count = entityManager.createQuery("select count(t)" + DIRECTORY_FROM + where, Long.class);
    parameters.forEach(count::setParameter);
    long total = count.getSingleResult();
    if (limit <= 0 || offset >= total) {
      return new ProfileSlice<>(List.of(), total);
    }
    // search_text starts with the name, so ordering by it orders by name, whatever the case and
    // accents; the identifier makes the order total. Technicians not rated yet go last, spelled out
    // because databases disagree on where nulls sort.
    var order = switch (criteria.sort()) {
      case NAME -> " order by t.searchText, t.id";
      case RATING -> " order by case when m.averageRating is null then 1 else 0 end, m.averageRating desc,"
          + " t.searchText, t.id";
      case COMPLETED_SERVICES -> " order by coalesce(m.completedServicesCount, 0) desc, t.searchText, t.id";
    };
    var query = entityManager.createQuery(
        "select t" + DIRECTORY_FROM + where + order, TechnicianProfilePersistenceEntity.class);
    parameters.forEach(query::setParameter);
    var content = query.setFirstResult((int) offset).setMaxResults(limit).getResultList().stream()
        .map(TechnicianProfilePersistenceAssembler::toDomainFromPersistence)
        .toList();
    return new ProfileSlice<>(content, total);
  }

  @Override
  public TechnicianProfile save(TechnicianProfile technician) {
    boolean isNew = technician.getUserProfileId() == null;
    var savedEntity = technicianProfilePersistenceRepository.save(
        TechnicianProfilePersistenceAssembler.toPersistenceFromDomain(technician));
    var savedTechnician = TechnicianProfilePersistenceAssembler.toDomainFromPersistence(savedEntity);
    if (isNew) {
      savedTechnician.onCreated();
      savedTechnician.domainEvents().forEach(eventPublisher::publishEvent);
      savedTechnician.clearDomainEvents();
    }
    return savedTechnician;
  }
}
