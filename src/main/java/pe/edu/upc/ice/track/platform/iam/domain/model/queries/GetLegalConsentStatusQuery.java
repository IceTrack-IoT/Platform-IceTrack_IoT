package pe.edu.upc.ice.track.platform.iam.domain.model.queries;

/**
 * Get legal consent status query
 * <p>
 *     This class represents the query that tells whether an account accepted the legal documents
 *     in force.
 * </p>
 * @param userId the id of the user
 */
public record GetLegalConsentStatusQuery(Long userId) {
}
