package pe.edu.upc.ice.track.platform.device.application.internal.commandservices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.DeviceExternalOwnerService;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.ExternalAssetManagementServiceForDevice;
import pe.edu.upc.ice.track.platform.device.application.internal.outboundservices.acl.ExternalServiceRequestServiceForDevice;
import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.CollectRemoteCommandsCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.IssueRemoteCommandCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.RecordRemoteCommandResultCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandIssuer;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandStatus;
import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;
import pe.edu.upc.ice.track.platform.device.domain.repositories.DeviceRepository;
import pe.edu.upc.ice.track.platform.device.domain.repositories.RemoteCommandRepository;
import pe.edu.upc.ice.track.platform.shared.test.util.ResultTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static pe.edu.upc.ice.track.platform.device.test.fixtures.DeviceDomainFixtures.*;

@ExtendWith(MockitoExtension.class)
class RemoteCommandCommandServiceImplTest {

  private static final Long TECHNICIAN_ID = 5L;
  private static final Long SERVICE_REQUEST_ID = 90L;

  @Mock
  private RemoteCommandRepository remoteCommandRepository;
  @Mock
  private DeviceRepository deviceRepository;
  @Mock
  private DeviceExternalOwnerService deviceExternalOwnerService;
  @Mock
  private ExternalAssetManagementServiceForDevice externalAssetManagementService;
  @Mock
  private ExternalServiceRequestServiceForDevice externalServiceRequestService;

  @InjectMocks
  private RemoteCommandCommandServiceImpl service;

  private void givenTechnicianWorkingOnUnit() {
    when(deviceExternalOwnerService.fetchTechnicianIdByUsername(USERNAME)).thenReturn(Optional.of(TECHNICIAN_ID));
    when(externalServiceRequestService.findOngoingServiceRequestId(TECHNICIAN_ID, EQUIPMENT_ID))
        .thenReturn(Optional.of(SERVICE_REQUEST_ID));
  }

  private void givenOwnerOfUnit() {
    when(deviceExternalOwnerService.fetchTechnicianIdByUsername(USERNAME)).thenReturn(Optional.empty());
    when(deviceExternalOwnerService.fetchOwnerIdByUsername(USERNAME)).thenReturn(Optional.of(OWNER_ID));
    when(externalAssetManagementService.existsEquipmentForOwner(EQUIPMENT_ID, OWNER_ID)).thenReturn(true);
  }

  private void givenPairedDevice() {
    when(deviceRepository.findByEquipmentId(EQUIPMENT_ID)).thenReturn(List.of(pairedDevice()));
  }

  private void givenSavePersists() {
    when(remoteCommandRepository.save(any(RemoteCommand.class))).thenAnswer(invocation -> invocation.getArgument(0));
  }

  @Test
  @DisplayName("handle(technician working on the unit, MAINTENANCE on) -> PENDING command for the paired board (AAA)")
  void technicianIssuesMaintenance() {
    // Arrange
    givenTechnicianWorkingOnUnit();
    givenPairedDevice();
    givenSavePersists();

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.MAINTENANCE, true));

    // Assert
    var command = ResultTestUtils.successValue(result);
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.PENDING);
    assertThat(command.getDeviceId()).isEqualTo(pairedDevice().getDeviceId());
    assertThat(command.getIssuer()).isEqualTo(RemoteCommandIssuer.TECHNICIAN);
    assertThat(command.getServiceRequestId()).isEqualTo(SERVICE_REQUEST_ID);
  }

  @Test
  @DisplayName("handle(technician without an ongoing request) -> ACCESS_DENIED, nothing stored (AAA)")
  void technicianNotOnUnitIsDenied() {
    // Arrange
    when(deviceExternalOwnerService.fetchTechnicianIdByUsername(USERNAME)).thenReturn(Optional.of(TECHNICIAN_ID));
    when(externalServiceRequestService.findOngoingServiceRequestId(TECHNICIAN_ID, EQUIPMENT_ID))
        .thenReturn(Optional.empty());

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.SIGNAL_TEST, null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("ACCESS_DENIED");
    verify(remoteCommandRepository, never()).save(any());
  }

  @Test
  @DisplayName("handle(owner, BUZZER_MUTE on) -> PENDING command given by the owner (AAA)")
  void ownerMutesBuzzer() {
    // Arrange
    givenOwnerOfUnit();
    givenPairedDevice();
    givenSavePersists();

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.BUZZER_MUTE, true));

    // Assert
    var command = ResultTestUtils.successValue(result);
    assertThat(command.getIssuer()).isEqualTo(RemoteCommandIssuer.OWNER);
    assertThat(command.getIssuerProfileId()).isEqualTo(OWNER_ID);
    assertThat(command.getServiceRequestId()).isNull();
  }

  @Test
  @DisplayName("handle(owner, MAINTENANCE) -> ACCESS_DENIED (AAA)")
  void ownerMayNotStartMaintenance() {
    // Arrange
    givenOwnerOfUnit();

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.MAINTENANCE, true));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("ACCESS_DENIED");
  }

  @Test
  @DisplayName("handle(owner of another unit) -> EQUIPMENT_NOT_FOUND (AAA)")
  void ownerOfOtherUnitGetsNotFound() {
    // Arrange
    when(deviceExternalOwnerService.fetchTechnicianIdByUsername(USERNAME)).thenReturn(Optional.empty());
    when(deviceExternalOwnerService.fetchOwnerIdByUsername(USERNAME)).thenReturn(Optional.of(OWNER_ID));
    when(externalAssetManagementService.existsEquipmentForOwner(EQUIPMENT_ID, OWNER_ID)).thenReturn(false);

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.BUZZER_MUTE, true));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("EQUIPMENT_NOT_FOUND");
  }

  @Test
  @DisplayName("handle(unit without a paired board) -> REMOTECOMMAND_CONFLICT (AAA)")
  void unitWithoutBoardConflicts() {
    // Arrange
    givenTechnicianWorkingOnUnit();
    when(deviceRepository.findByEquipmentId(EQUIPMENT_ID)).thenReturn(List.of(revokedDevice()));

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.SIGNAL_TEST, null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("REMOTECOMMAND_CONFLICT");
  }

  @Test
  @DisplayName("handle(MAINTENANCE without active) -> VALIDATION_ERROR (AAA)")
  void switchedCommandNeedsActive() {
    // Arrange
    givenTechnicianWorkingOnUnit();
    givenPairedDevice();

    // Act
    var result = service.handle(new IssueRemoteCommandCommand(USERNAME, EQUIPMENT_ID, RemoteCommandType.MAINTENANCE, null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("VALIDATION_ERROR");
  }

  @Test
  @DisplayName("handle(collect) -> open commands marked DELIVERED, oldest first (AAA)")
  void collectDeliversOpenCommands() {
    // Arrange
    var now = Instant.now();
    var first = RemoteCommand.issue(DEVICE_ID, EQUIPMENT_ID, RemoteCommandType.MAINTENANCE, true,
        RemoteCommandIssuer.TECHNICIAN, TECHNICIAN_ID, SERVICE_REQUEST_ID, now.minusSeconds(5));
    var second = RemoteCommand.issue(DEVICE_ID, EQUIPMENT_ID, RemoteCommandType.SIGNAL_TEST, null,
        RemoteCommandIssuer.TECHNICIAN, TECHNICIAN_ID, SERVICE_REQUEST_ID, now.minusSeconds(2));
    when(remoteCommandRepository.findOpenByDeviceId(eq(DEVICE_ID), any())).thenReturn(List.of(first, second));
    givenSavePersists();

    // Act
    var collected = service.handle(new CollectRemoteCommandsCommand(DEVICE_ID));

    // Assert
    assertThat(collected).extracting(RemoteCommand::getStatus)
        .containsExactly(RemoteCommandStatus.DELIVERED, RemoteCommandStatus.DELIVERED);
    assertThat(collected).extracting(RemoteCommand::getType)
        .containsExactly(RemoteCommandType.MAINTENANCE, RemoteCommandType.SIGNAL_TEST);
  }

  @Test
  @DisplayName("handle(result for the board's command) -> APPLIED with the resulting state (AAA)")
  void recordsResult() {
    // Arrange
    var command = RemoteCommand.issue(DEVICE_ID, EQUIPMENT_ID, RemoteCommandType.BUZZER_MUTE, true,
        RemoteCommandIssuer.OWNER, OWNER_ID, null, Instant.now());
    var state = new DeviceSignalState(true, true, false, null);
    when(remoteCommandRepository.findByCommandUid(command.getCommandUid())).thenReturn(Optional.of(command));
    givenSavePersists();

    // Act
    var result = service.handle(new RecordRemoteCommandResultCommand(DEVICE_ID, command.getCommandUid(), true, null, state));

    // Assert
    var answered = ResultTestUtils.successValue(result);
    assertThat(answered.getStatus()).isEqualTo(RemoteCommandStatus.APPLIED);
    assertThat(answered.getResultingState()).isEqualTo(state);
  }

  @Test
  @DisplayName("handle(result for another board's command) -> REMOTECOMMAND_NOT_FOUND (AAA)")
  void resultOfOtherBoardIsNotFound() {
    // Arrange
    var command = RemoteCommand.issue(OTHER_DEVICE_ID, EQUIPMENT_ID, RemoteCommandType.BUZZER_MUTE, true,
        RemoteCommandIssuer.OWNER, OWNER_ID, null, Instant.now());
    when(remoteCommandRepository.findByCommandUid(command.getCommandUid())).thenReturn(Optional.of(command));

    // Act
    var result = service.handle(new RecordRemoteCommandResultCommand(DEVICE_ID, command.getCommandUid(), true, null, null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("REMOTECOMMAND_NOT_FOUND");
  }

  @Test
  @DisplayName("handle(result after the deadline) -> REMOTECOMMAND_CONFLICT and the command expires (AAA)")
  void lateResultConflicts() {
    // Arrange
    var command = RemoteCommand.issue(DEVICE_ID, EQUIPMENT_ID, RemoteCommandType.SIGNAL_TEST, null,
        RemoteCommandIssuer.TECHNICIAN, TECHNICIAN_ID, SERVICE_REQUEST_ID, Instant.now().minusSeconds(600));
    when(remoteCommandRepository.findByCommandUid(command.getCommandUid())).thenReturn(Optional.of(command));
    givenSavePersists();

    // Act
    var result = service.handle(new RecordRemoteCommandResultCommand(DEVICE_ID, command.getCommandUid(), true, null, null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("REMOTECOMMAND_CONFLICT");
    assertThat(command.getStatus()).isEqualTo(RemoteCommandStatus.EXPIRED);
  }

  @Test
  @DisplayName("handle(result for an unknown command) -> REMOTECOMMAND_NOT_FOUND (AAA)")
  void unknownResultIsNotFound() {
    // Arrange
    var uid = UUID.randomUUID();
    when(remoteCommandRepository.findByCommandUid(uid)).thenReturn(Optional.empty());

    // Act
    var result = service.handle(new RecordRemoteCommandResultCommand(DEVICE_ID, uid, false, "x", null));

    // Assert
    assertThat(ResultTestUtils.failureError(result).code()).isEqualTo("REMOTECOMMAND_NOT_FOUND");
  }
}
