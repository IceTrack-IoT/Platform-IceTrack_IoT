package pe.edu.upc.ice.track.platform.iam.application.internal.commandservices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.iam.application.internal.outboundservices.hashing.HashingService;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ChangeAccountStatusCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ProvisionAdministratorCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.RefreshTokenRepository;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.RoleRepository;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.edu.upc.ice.track.platform.iam.test.fixtures.IamDomainFixtures.*;
import static pe.edu.upc.ice.track.platform.shared.test.util.ResultTestUtils.failureError;
import static pe.edu.upc.ice.track.platform.shared.test.util.ResultTestUtils.successValue;

@ExtendWith(MockitoExtension.class)
class AccountAdministrationCommandServiceImplTest {

  private static final String ADMIN_PASSWORD = "a-long-admin-password";

  @Mock
  private UserRepository userRepository;
  @Mock
  private RoleRepository roleRepository;
  @Mock
  private RefreshTokenRepository refreshTokenRepository;
  @Mock
  private HashingService hashingService;

  @InjectMocks
  private AccountAdministrationCommandServiceImpl service;

  private void givenSavePersists() {
    when(userRepository.save(any(User.class))).thenAnswer(invocation -> persisted(invocation.getArgument(0)));
  }

  @Test
  @DisplayName("handle(ProvisionAdministratorCommand, new username) -> creates an ADMIN_ROLE account with the hashed password (AAA)")
  void provisionsNewAdministrator() {
    // Arrange
    when(userRepository.findByUsername("operator")).thenReturn(Optional.empty());
    when(roleRepository.findByName(Roles.ADMIN_ROLE)).thenReturn(Optional.of(adminRole()));
    when(hashingService.encode(ADMIN_PASSWORD)).thenReturn(ENCODED_PASSWORD);
    givenSavePersists();

    // Act
    var admin = service.handle(new ProvisionAdministratorCommand(" operator ", ADMIN_PASSWORD));

    // Assert
    assertThat(admin).isPresent();
    assertThat(admin.get().hasRole(Roles.ADMIN_ROLE)).isTrue();
    assertThat(admin.get().getUsername()).isEqualTo("operator");
    assertThat(admin.get().getPassword()).isEqualTo(ENCODED_PASSWORD);
  }

  @Test
  @DisplayName("handle(ProvisionAdministratorCommand, blank username or short password) -> nothing is created (AAA)")
  void skipsMissingOrWeakConfiguration() {
    // Act & Assert
    assertThat(service.handle(new ProvisionAdministratorCommand("", ADMIN_PASSWORD))).isEmpty();
    assertThat(service.handle(new ProvisionAdministratorCommand("operator", "short"))).isEmpty();
    verifyNoInteractions(userRepository, roleRepository, hashingService);
  }

  @Test
  @DisplayName("handle(ProvisionAdministratorCommand, username of an owner) -> the owner is left alone (AAA)")
  void neverTakesOverAnotherAccount() {
    // Arrange
    when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(localOwner()));

    // Act
    var admin = service.handle(new ProvisionAdministratorCommand(USERNAME, ADMIN_PASSWORD));

    // Assert
    assertThat(admin).isEmpty();
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("handle(ProvisionAdministratorCommand, existing administrator, new password) -> its password is updated (AAA)")
  void rotatesTheAdministratorPassword() {
    // Arrange
    when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(localAdmin()));
    when(hashingService.matches(ADMIN_PASSWORD, ENCODED_PASSWORD)).thenReturn(false);
    when(hashingService.encode(ADMIN_PASSWORD)).thenReturn("{bcrypt}rotated");
    givenSavePersists();

    // Act
    var admin = service.handle(new ProvisionAdministratorCommand(USERNAME, ADMIN_PASSWORD));

    // Assert
    assertThat(admin).map(User::getPassword).contains("{bcrypt}rotated");
  }

  @Test
  @DisplayName("handle(ChangeAccountStatusCommand, suspend) -> the account is suspended and its sessions revoked (AAA)")
  void suspendsAnAccount() {
    // Arrange
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(localOwner()));
    when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    var result = service.handle(new ChangeAccountStatusCommand(USER_ID, true));

    // Assert
    assertThat(successValue(result).isDisabled()).isTrue();
    verify(refreshTokenRepository).revokeAllByUserId(USER_ID);
  }

  @Test
  @DisplayName("handle(ChangeAccountStatusCommand, reactivate) -> the suspension is lifted, no session revoked (AAA)")
  void reactivatesAnAccount() {
    // Arrange
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(suspendedOwner()));
    when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    var result = service.handle(new ChangeAccountStatusCommand(USER_ID, false));

    // Assert
    assertThat(successValue(result).isDisabled()).isFalse();
    verifyNoInteractions(refreshTokenRepository);
  }

  @Test
  @DisplayName("handle(ChangeAccountStatusCommand) -> the administrator cannot be suspended; an unknown account is not found (AAA)")
  void refusesAdministratorAndUnknownAccounts() {
    // Arrange
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(localAdmin()));
    when(userRepository.findById(OTHER_USER_ID)).thenReturn(Optional.empty());

    // Act & Assert
    assertThat(failureError(service.handle(new ChangeAccountStatusCommand(USER_ID, true))).code())
        .isEqualTo("ACCOUNT_CONFLICT");
    assertThat(failureError(service.handle(new ChangeAccountStatusCommand(OTHER_USER_ID, true))).code())
        .isEqualTo("USER_NOT_FOUND");
    verify(userRepository, never()).save(any());
  }
}
