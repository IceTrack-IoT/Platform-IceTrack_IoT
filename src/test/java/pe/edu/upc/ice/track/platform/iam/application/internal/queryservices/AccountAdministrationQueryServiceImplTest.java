package pe.edu.upc.ice.track.platform.iam.application.internal.queryservices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.iam.application.internal.outboundservices.acl.ExternalProfileService;
import pe.edu.upc.ice.track.platform.iam.application.results.AdministeredAccount;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetAccountsQuery;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.AuthProvider;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.UserRepository;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;
import static pe.edu.upc.ice.track.platform.iam.test.fixtures.IamDomainFixtures.*;

@ExtendWith(MockitoExtension.class)
class AccountAdministrationQueryServiceImplTest {

  @Mock
  private UserRepository userRepository;
  @Mock
  private ExternalProfileService externalProfileService;

  @InjectMocks
  private AccountAdministrationQueryServiceImpl service;

  private void givenAccounts() {
    var rosa = new User(1L, "rosa", ENCODED_PASSWORD, ownerRole(), AuthProvider.LOCAL, null);
    var luis = new User(2L, "luis", ENCODED_PASSWORD, technicianRole(), AuthProvider.LOCAL, null, true);
    var operator = new User(3L, "operator", ENCODED_PASSWORD, adminRole(), AuthProvider.LOCAL, null);
    when(userRepository.findAll()).thenReturn(List.of(rosa, luis, operator));
    when(externalProfileService.fetchHolders(anyCollection())).thenReturn(Map.of(
        1L, new ExternalProfileService.Holder("Rosa Peña", "rosa@example.com"),
        2L, new ExternalProfileService.Holder("Luis Diaz", "luis@example.com")));
  }

  @Test
  @DisplayName("handle(GetAccountsQuery, no filter) -> every account by username, with its holder (AAA)")
  void listsEveryAccount() {
    // Arrange
    givenAccounts();

    // Act
    var page = service.handle(new GetAccountsQuery(null, null, null, 0, 20));

    // Assert
    assertThat(page.totalElements()).isEqualTo(3);
    assertThat(page.items()).extracting(account -> account.user().getUsername())
        .containsExactly("luis", "operator", "rosa");
    assertThat(page.items().get(1).fullName()).isNull();
  }

  @Test
  @DisplayName("handle(GetAccountsQuery) -> filters by role, status and text in the name or email (AAA)")
  void filters() {
    // Arrange
    givenAccounts();

    // Act & Assert
    assertThat(service.handle(new GetAccountsQuery(Roles.OWNER_ROLE, null, null, 0, 20)).items())
        .extracting(AdministeredAccount::fullName).containsExactly("Rosa Peña");
    assertThat(service.handle(new GetAccountsQuery(null, true, null, 0, 20)).items())
        .extracting(account -> account.user().getUsername()).containsExactly("luis");
    assertThat(service.handle(new GetAccountsQuery(null, null, "LUIS@", 0, 20)).totalElements()).isEqualTo(1);
  }

  @Test
  @DisplayName("handle(GetAccountsQuery, second page of one) -> the second account; the total stays (AAA)")
  void pages() {
    // Arrange
    givenAccounts();

    // Act
    var page = service.handle(new GetAccountsQuery(null, null, null, 1, 1));

    // Assert
    assertThat(page.items()).extracting(account -> account.user().getUsername()).containsExactly("operator");
    assertThat(page.totalElements()).isEqualTo(3);
  }

  @Test
  @DisplayName("new GetAccountsQuery(invalid page) -> IllegalArgumentException (AAA)")
  void validatesThePage() {
    // Act & Assert
    assertThatThrownBy(() -> new GetAccountsQuery(null, null, null, -1, 20)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new GetAccountsQuery(null, null, null, 0, 101)).isInstanceOf(IllegalArgumentException.class);
  }
}
