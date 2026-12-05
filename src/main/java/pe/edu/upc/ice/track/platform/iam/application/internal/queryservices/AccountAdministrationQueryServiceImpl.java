package pe.edu.upc.ice.track.platform.iam.application.internal.queryservices;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.iam.application.internal.outboundservices.acl.ExternalProfileService;
import pe.edu.upc.ice.track.platform.iam.application.queryservices.AccountAdministrationQueryService;
import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccount;
import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccountPage;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetAccountsQuery;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.UserRepository;

import java.util.Comparator;
import java.util.Locale;

/**
 * Default implementation of {@link AccountAdministrationQueryService}.
 *
 * <p>The names and email addresses live in the profiles context, so the filters run here, over every
 * account and its holder, and the page is cut afterwards. That is enough while the platform counts its
 * accounts in thousands.</p>
 */
@Service
public class AccountAdministrationQueryServiceImpl implements AccountAdministrationQueryService {

  private final UserRepository userRepository;
  private final ExternalProfileService externalProfileService;

  public AccountAdministrationQueryServiceImpl(UserRepository userRepository,
                                               ExternalProfileService externalProfileService) {
    this.userRepository = userRepository;
    this.externalProfileService = externalProfileService;
  }

  // inherited javadoc
  @Override
  @Transactional(readOnly = true)
  public AdministeredAccountPage handle(GetAccountsQuery query) {
    var users = userRepository.findAll().stream()
        .filter(user -> query.role() == null || user.hasRole(query.role()))
        .filter(user -> query.disabled() == null || user.isDisabled() == query.disabled())
        .toList();
    var holders = externalProfileService.fetchHolders(users.stream().map(User::getId).toList());
    var search = query.search() == null ? "" : query.search().strip().toLowerCase(Locale.ROOT);
    var matching = users.stream()
        .map(user -> {
          var holder = holders.get(user.getId());
          return new AdministeredAccount(user, holder == null ? null : holder.fullName(),
              holder == null ? null : holder.email());
        })
        .filter(account -> search.isEmpty() || contains(account.user().getUsername(), search)
            || contains(account.fullName(), search) || contains(account.email(), search))
        .sorted(Comparator.comparing((AdministeredAccount account) -> account.user().getUsername(),
            String.CASE_INSENSITIVE_ORDER))
        .toList();
    var from = (int) Math.min((long) query.page() * query.size(), matching.size());
    var to = Math.min(from + query.size(), matching.size());
    return new AdministeredAccountPage(matching.subList(from, to), matching.size(), query.page(), query.size());
  }

  private static boolean contains(String value, String search) {
    return value != null && value.toLowerCase(Locale.ROOT).contains(search);
  }
}
