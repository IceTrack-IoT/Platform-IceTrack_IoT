package pe.edu.upc.ice.track.platform.notifications.interfaces.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import pe.edu.upc.ice.track.platform.notifications.application.commandservices.TechnicianBroadcastCommandService;
import pe.edu.upc.ice.track.platform.notifications.application.internal.commandservices.TechnicianBroadcastCommandServiceImpl;
import pe.edu.upc.ice.track.platform.notifications.application.internal.outboundservices.push.PushGateway;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.BroadcastToTechniciansCommand;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResource;
import pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources.TechnicianBroadcastResultResource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Broadcasts to the technicians' topic: the operator key, the payload and the command rules. */
@ExtendWith(MockitoExtension.class)
class TechnicianBroadcastsControllerTest {

  private static final TechnicianBroadcastResource NOTICE =
      new TechnicianBroadcastResource(" Scheduled maintenance ", "IceTrack will be unavailable on Sunday.");

  @Mock
  private PushGateway pushGateway;

  private TechnicianBroadcastsController controller(String operatorKey) {
    return new TechnicianBroadcastsController(new TechnicianBroadcastCommandServiceImpl(pushGateway), operatorKey);
  }

  @Test
  @DisplayName("broadcast(valid key) -> 202 and the notice goes to the technicians' topic, typed BROADCAST (AAA)")
  void validKeyBroadcasts() {
    // Arrange
    when(pushGateway.sendToTopic(anyString(), anyString(), anyString(), anyMap())).thenReturn(true);

    // Act
    var response = controller("s3cret").broadcast("s3cret", NOTICE);

    // Assert
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isEqualTo(
        new TechnicianBroadcastResultResource(TechnicianBroadcastCommandService.TECHNICIANS_TOPIC, true));
    @SuppressWarnings("unchecked")
    ArgumentCaptor<Map<String, String>> data = ArgumentCaptor.forClass(Map.class);
    verify(pushGateway).sendToTopic(eq("role_technician_role"), eq("Scheduled maintenance"),
        eq("IceTrack will be unavailable on Sunday."), data.capture());
    assertThat(data.getValue()).containsExactly(Map.entry("type", "BROADCAST"));
  }

  @Test
  @DisplayName("broadcast(missing or wrong key, or no key configured) -> 403 and nothing is pushed (AAA)")
  void otherwiseRefused() {
    // Act & Assert
    assertThat(controller("s3cret").broadcast(null, NOTICE).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(controller("s3cret").broadcast("guess", NOTICE).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(controller("").broadcast("", NOTICE).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    verifyNoInteractions(pushGateway);
  }

  @Test
  @DisplayName("new BroadcastToTechniciansCommand(blank or too long) -> IllegalArgumentException (AAA)")
  void commandRules() {
    // Act & Assert
    assertThatThrownBy(() -> new BroadcastToTechniciansCommand(" ", "body")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new BroadcastToTechniciansCommand("title", "a".repeat(241)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(new BroadcastToTechniciansCommand("a".repeat(65), " body ").body()).isEqualTo("body");
  }
}
