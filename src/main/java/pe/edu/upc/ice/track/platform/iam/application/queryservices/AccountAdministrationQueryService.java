package pe.edu.upc.ice.track.platform.iam.application.queryservices;

import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccountPage;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetAccountsQuery;

/** Application contract for the administrator's reads of the platform's accounts. */
public interface AccountAdministrationQueryService {

  /**
   * @param query the filters and the page
   * @return the page of accounts, by username
   */
  AdministeredAccountPage handle(GetAccountsQuery query);
}
