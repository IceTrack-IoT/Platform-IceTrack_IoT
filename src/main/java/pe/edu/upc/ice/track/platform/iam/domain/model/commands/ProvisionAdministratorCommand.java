package pe.edu.upc.ice.track.platform.iam.domain.model.commands;

/**
 * Command to make sure the platform operator's account exists, from configuration.
 *
 * @param username the administrator's username; blank leaves the platform without one
 * @param password the administrator's password, in plain text; applied on every start
 */
public record ProvisionAdministratorCommand(String username, String password) {
}
