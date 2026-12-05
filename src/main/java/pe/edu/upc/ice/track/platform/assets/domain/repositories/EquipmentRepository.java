package pe.edu.upc.ice.track.platform.assets.domain.repositories;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.Equipment;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.EquipmentPage;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.EquipmentType;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.StatusEquipment;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Equipment repository port.
 *
 * <p>Implemented by {@code EquipmentRepositoryImpl} in the infrastructure layer, which is also the
 * place where the {@code EquipmentRegisteredEvent} of a brand new unit is published.</p>
 *
 * <p>Owner-scoped lookups join {@code equipments} with {@code sites}: a unit has no owner column
 * of its own, it belongs to whoever owns the site it is installed at. Joining here, once, keeps
 * that rule in a single place instead of spreading it across the query services.</p>
 *
 * <p>Pagination is expressed as a page index and a page size and answered with the domain
 * {@link EquipmentPage} rather than through a framework page type, so that this port stays free of
 * any framework type.</p>
 *
 * <p>Every unit this port answers carries the name of its site, attached from the same join, so a
 * caller can show a unit with its site without reading the site itself.</p>
 */
public interface EquipmentRepository {

  /**
   * Find a unit by its identifier, whatever its owner.
   *
   * @param equipmentId the unit identifier
   * @return the unit, or empty when no unit carries that identifier
   */
  Optional<Equipment> findById(Long equipmentId);

  /**
   * Find the names of a set of units, in one read.
   *
   * @param equipmentIds the unit identifiers; {@code null} or empty yields no name
   * @return the names by unit identifier, without the units that do not exist
   */
  Map<Long, String> findNamesByIds(Collection<Long> equipmentIds);

  /**
   * Find every unit installed at a site.
   *
   * @param siteId the site identifier
   * @return the units of that site, empty when it has none
   */
  List<Equipment> findBySiteId(Long siteId);

  /**
   * Find one page of the units of an owner, optionally narrowed by site, status, type and a
   * free-text search, together with the number of units matching across every page.
   *
   * <p>A {@code null} filter does not restrict that dimension, and neither does a blank
   * {@code search}. Every filter is combined with the ownership rule, never in place of it, so no
   * combination of filters reaches a unit of another owner. This is the query behind the
   * dashboard listing and filters, so it is served by the indexes on {@code site_id},
   * on {@code (status, equipment_type)} and by the join on the owner's
   * {@code owner_profiles_id}.</p>
   *
   * @param ownerId       the owner identifier; required
   * @param siteId        restrict to a single site, may be {@code null}
   * @param status        restrict to a single status, may be {@code null}
   * @param equipmentType restrict to a single type, may be {@code null}
   * @param search        case-insensitive text matched against the unit name or uid, may be
   *                      {@code null}
   * @param page          zero-based page index; not negative
   * @param size          maximum number of units the page may hold; strictly positive
   * @return the matching units of that page and the total count, an empty page when the owner is
   *         missing
   * @throws IllegalArgumentException when the page index is negative or the size is not positive
   */
  EquipmentPage findPageByOwnerId(
      Long ownerId, Long siteId, StatusEquipment status, EquipmentType equipmentType, String search,
      int page, int size);

  /**
   * Find every unit of an owner, optionally narrowed by site and by a set of statuses, ordered by
   * name and then by identifier.
   *
   * <p>The whole directory in one read, with no paging and no cap: its callers need the identity of
   * every unit the owner has, and a truncated directory would silently hide units from them. The
   * filters are combined with the ownership rule, never in place of it.</p>
   *
   * @param ownerId  the owner identifier; required
   * @param siteId   restrict to a single site, may be {@code null}
   * @param statuses restrict to these statuses; {@code null} or empty does not restrict
   * @return the matching units, empty when the owner is missing or owns none
   */
  List<Equipment> findAllByOwnerId(Long ownerId, Long siteId, Set<StatusEquipment> statuses);

  /**
   * Check whether a unit's own identifier is already taken.
   *
   * <p>Backs the uniqueness rule on {@code equipment_uid}: the check runs before the insert so
   * the caller gets a conflict rather than a constraint violation, while the unique constraint on
   * the column remains the real guarantee under concurrency.</p>
   *
   * @param uid the unit's own identifier
   * @return {@code true} when some unit already uses it
   */
  boolean existsByUid(String uid);

  /**
   * Find a unit by the uid printed on the device.
   *
   * <p>Exists for Device Management, which learns about a unit from the board itself when it
   * reports the uid it was flashed with, and has no identifier of its own to search by.</p>
   *
   * @param uid the unit's own identifier, unique across the platform
   * @return the unit, or empty when no unit carries that uid
   */
  Optional<Equipment> findByUid(String uid);

  /**
   * Find every unit currently shown as connected.
   *
   * <p>Exists for Monitoring and Alerting, which checks these units for silence: only a unit that is
   * online can stop reporting.</p>
   *
   * @return the units whose {@code online} flag is set, by ascending identifier
   */
  List<Equipment> findOnline();

  /**
   * Find every unit of the platform, whatever its owner, for the administrator.
   *
   * @return the units, by ascending identifier, with their site names
   */
  List<Equipment> findAll();

  /**
   * Persist a unit, inserting it when it is new and updating it otherwise.
   *
   * @param equipment the unit to persist
   * @return the persisted unit, carrying its identity and having published its registration event
   *         when it was new
   */
  Equipment save(Equipment equipment);

  /**
   * Increments the edge configuration version of a unit, atomically.
   *
   * <p>The only way the version changes. Concurrent increments are serialized by the database, so
   * each one yields a distinct version, and {@link #save} never writes the column back.</p>
   *
   * @param equipmentId the unit identifier
   * @return the new version, or empty when the unit does not exist
   */
  Optional<Integer> incrementConfigVersion(Long equipmentId);

  /**
   * Reads the current edge configuration version of a unit.
   *
   * @param equipmentId the unit identifier
   * @return the version, or empty when the unit does not exist
   */
  Optional<Integer> findConfigVersion(Long equipmentId);
}