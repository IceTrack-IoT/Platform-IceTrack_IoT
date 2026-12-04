package pe.edu.upc.ice.track.platform.profiles.domain.model.queries;

/**
 * Query for the technicians that completed at least one service request of an owner.
 *
 * @param ownerProfileId the owner; {@code null} is answered with no technician
 */
public record GetTechniciansWhoServedOwnerQuery(Long ownerProfileId) {
}
