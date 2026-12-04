package pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.specifications;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestStatus;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.EquipmentPersistenceEntity;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.SitePersistenceEntity;
import pe.edu.upc.ice.track.platform.assets.infrastructure.persistence.jpa.entities.ThresholdChangeRequestPersistenceEntity;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;

/**
 * Criteria API specifications over {@link ThresholdChangeRequestPersistenceEntity}.
 *
 * <p>The scope of the caller and the optional filters are separate specifications, combined with
 * {@code AND}, so a filter can only narrow what the scope reaches.</p>
 */
public final class ThresholdChangeRequestPersistenceSpecifications {

  private static final String EQUIPMENT_ID = "equipmentId";
  private static final String TECHNICIAN_ID = "technicianId";
  private static final String STATUS = "status";
  private static final String IDENTIFIER = "id";
  private static final String SITE_ID = "siteId";
  private static final String SITE_OWNER_PROFILES_ID = "ownerProfilesId";

  private ThresholdChangeRequestPersistenceSpecifications() {
  }

  /**
   * Restricts to the requests made on the units installed at the sites of an owner.
   *
   * @param ownerProfilesId the owner's profile identifier; required
   * @return the specification
   */
  public static Specification<ThresholdChangeRequestPersistenceEntity> onEquipmentOwnedBy(Long ownerProfilesId) {
    Objects.requireNonNull(ownerProfilesId, "ownerProfilesId must not be null");
    return (root, query, criteriaBuilder) -> {
      var ownedEquipmentIds = Objects.requireNonNull(query, "query must not be null").subquery(Long.class);
      var equipment = ownedEquipmentIds.from(EquipmentPersistenceEntity.class);
      var site = ownedEquipmentIds.from(SitePersistenceEntity.class);
      ownedEquipmentIds
          .select(equipment.<Long>get(IDENTIFIER))
          .where(
              criteriaBuilder.equal(equipment.get(SITE_ID), site.get(IDENTIFIER)),
              criteriaBuilder.equal(site.get(SITE_OWNER_PROFILES_ID), ownerProfilesId));
      return root.get(EQUIPMENT_ID).in(ownedEquipmentIds);
    };
  }

  /**
   * Restricts to the requests a technician made.
   *
   * @param technicianId the technician profile identifier; required
   * @return the specification
   */
  public static Specification<ThresholdChangeRequestPersistenceEntity> requestedBy(Long technicianId) {
    Objects.requireNonNull(technicianId, "technicianId must not be null");
    return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get(TECHNICIAN_ID), technicianId);
  }

  /**
   * Applies the optional filters of a listing.
   *
   * @param statuses    restrict to these statuses; empty restricts nothing
   * @param equipmentId restrict to one unit, or {@code null}
   * @return the specification
   */
  public static Specification<ThresholdChangeRequestPersistenceEntity> matching(
      Set<ThresholdChangeRequestStatus> statuses, Long equipmentId) {
    return (root, query, criteriaBuilder) -> {
      var predicates = new ArrayList<Predicate>();
      if (!statuses.isEmpty()) {
        predicates.add(root.get(STATUS).in(statuses));
      }
      if (equipmentId != null) {
        predicates.add(criteriaBuilder.equal(root.get(EQUIPMENT_ID), equipmentId));
      }
      return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
    };
  }
}
