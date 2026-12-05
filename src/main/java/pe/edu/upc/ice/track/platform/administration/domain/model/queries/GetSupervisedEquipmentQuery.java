package pe.edu.upc.ice.track.platform.administration.domain.model.queries;

/**
 * Query for every unit of the platform, for the administrator.
 *
 * @param search text matched, ignoring case, against the unit, its site and its owner; {@code null} or
 *               blank for none
 */
public record GetSupervisedEquipmentQuery(String search) {
}
