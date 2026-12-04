package pe.edu.upc.ice.track.platform.assets.domain.model.queries;

import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.CallerRole;

/**
 * Query to fetch one threshold change request the caller may read.
 *
 * @param thresholdChangeRequestId identifier of the request; required
 * @param username                 username of the authenticated caller; required
 * @param callerRole               the role the caller acts in; {@code null} is treated as
 *                                 {@link CallerRole#OWNER}
 */
public record GetThresholdChangeRequestByIdQuery(
    Long thresholdChangeRequestId, String username, CallerRole callerRole) {
}
