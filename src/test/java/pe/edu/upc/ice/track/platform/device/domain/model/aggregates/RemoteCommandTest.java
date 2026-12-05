package pe.edu.upc.ice.track.platform.device.domain.model.aggregates;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RemoteCommandTest {

  private static final Instant T0 = Instant.parse("2026-12-04T16:30:00Z");
  private static final DeviceSignalState MAINTENANCE_ON =
      new DeviceSignalState(false, false, true, T0.plusSeconds(7200));

  private static RemoteCommand maintenanceOn() {
    return RemoteCommand.issue(20L, 10L, RemoteCommandType.MAINTENANCE, true, RemoteCommandIssuer.TECHNICIAN,
        5L, 90L, T0);
  }

  @Test
  @DisplayName("issue(...) -> PENDING, expires two minutes later (AAA)")
  void issuesPendingCommand() {
    // Act
    var command = maintenanceOn();

    // Assert
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.PENDING);
    assertThat(command.getExpiresAt()).isEqualTo(T0.plus(RemoteCommand.ANSWER_TIMEOUT));
    assertThat(command.getCommandUid()).isNotNull();
  }

  @Test
  @DisplayName("issue(switched without active / signal test with active) -> IllegalArgumentException (AAA)")
  void validatesActive() {
    // Act & Assert
    assertThatThrownBy(() -> RemoteCommand.issue(20L, 10L, RemoteCommandType.BUZZER_MUTE, null,
        RemoteCommandIssuer.OWNER, 42L, null, T0)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> RemoteCommand.issue(20L, 10L, RemoteCommandType.SIGNAL_TEST, true,
        RemoteCommandIssuer.TECHNICIAN, 5L, 90L, T0)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  @DisplayName("deliver then complete -> DELIVERED, then APPLIED with the resulting state; same answer again is a no-op (AAA)")
  void deliversAndCompletes() {
    // Arrange
    var command = maintenanceOn();

    // Act
    command.deliver(T0.plusSeconds(3));
    command.deliver(T0.plusSeconds(6));
    command.complete(true, null, MAINTENANCE_ON, T0.plusSeconds(4));
    command.complete(true, null, MAINTENANCE_ON, T0.plusSeconds(9));

    // Assert
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.APPLIED);
    assertThat(command.getDeliveredAt()).isEqualTo(T0.plusSeconds(3));
    assertThat(command.getCompletedAt()).isEqualTo(T0.plusSeconds(4));
    assertThat(command.getResultingState()).isEqualTo(MAINTENANCE_ON);
  }

  @Test
  @DisplayName("complete(other answer after APPLIED) -> IllegalStateException (AAA)")
  void refusesSecondDifferentAnswer() {
    // Arrange
    var command = maintenanceOn();
    command.complete(true, null, MAINTENANCE_ON, T0.plusSeconds(4));

    // Act & Assert
    assertThatThrownBy(() -> command.complete(false, "late", null, T0.plusSeconds(5)))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("statusAt(after deadline) -> EXPIRED; deliver and complete are refused, expire records it (AAA)")
  void expiresUnanswered() {
    // Arrange
    var command = maintenanceOn();
    var late = T0.plus(RemoteCommand.ANSWER_TIMEOUT);

    // Act & Assert
    assertThat(command.statusAt(late)).isEqualTo(RemoteCommandStatus.EXPIRED);
    assertThat(command.isOpenAt(late)).isFalse();
    assertThatThrownBy(() -> command.deliver(late)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> command.complete(true, null, MAINTENANCE_ON, late))
        .isInstanceOf(IllegalStateException.class);
    command.expire(late);
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.EXPIRED);
  }

  @Test
  @DisplayName("complete(rejected with a long detail) -> REJECTED, detail cut to 160 characters (AAA)")
  void rejectsWithDetail() {
    // Arrange
    var command = RemoteCommand.issue(20L, 10L, RemoteCommandType.BUZZER_MUTE, true, RemoteCommandIssuer.OWNER,
        42L, null, T0);

    // Act
    command.complete(false, "x".repeat(200), null, T0.plusSeconds(4));

    // Assert
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.REJECTED);
    assertThat(command.getDetail()).hasSize(RemoteCommand.MAX_DETAIL_LENGTH);
  }

  @Test
  @DisplayName("mayIssue -> technician everything, owner only BUZZER_MUTE (AAA)")
  void issuerPermissions() {
    // Act & Assert
    assertThat(RemoteCommandIssuer.TECHNICIAN.mayIssue(RemoteCommandType.MAINTENANCE)).isTrue();
    assertThat(RemoteCommandIssuer.OWNER.mayIssue(RemoteCommandType.BUZZER_MUTE)).isTrue();
    assertThat(RemoteCommandIssuer.OWNER.mayIssue(RemoteCommandType.MAINTENANCE)).isFalse();
    assertThat(RemoteCommandIssuer.OWNER.mayIssue(RemoteCommandType.SIGNAL_TEST)).isFalse();
  }
}
