package pe.edu.upc.ice.track.platform.iam.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccount;
import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccountPage;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources.AdministeredAccountResource;
import pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources.PagedAdministeredAccountResource;

/** Maps the administrator's view of accounts to its resources. */
public final class AdministeredAccountResourceFromResultAssembler {

  private AdministeredAccountResourceFromResultAssembler() {
  }

  /**
   * @param account the account and its holder
   * @return the resource
   */
  public static AdministeredAccountResource toResourceFromResult(AdministeredAccount account) {
    var user = account.user();
    return new AdministeredAccountResource(user.getId(), user.getUsername(), user.getRoleName(),
        user.getProviderName(), account.fullName(), account.email(), user.isDisabled());
  }

  /**
   * @param user an account whose status just changed; its holder is not read again
   * @return the resource, without name and email
   */
  public static AdministeredAccountResource toResourceFromEntity(User user) {
    return toResourceFromResult(new AdministeredAccount(user, null, null));
  }

  /**
   * @param page the page of accounts
   * @return the paged resource
   */
  public static PagedAdministeredAccountResource toResourceFromResult(AdministeredAccountPage page) {
    var totalPages = Math.max(1, (int) Math.ceil((double) page.totalElements() / page.size()));
    return new PagedAdministeredAccountResource(
        page.items().stream().map(AdministeredAccountResourceFromResultAssembler::toResourceFromResult).toList(),
        page.page(), page.size(), page.totalElements(), totalPages);
  }
}
