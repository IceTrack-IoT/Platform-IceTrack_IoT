package pe.edu.upc.ice.track.platform.notifications.application.internal.commandservices;

import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.notifications.application.commandservices.TechnicianBroadcastCommandService;
import pe.edu.upc.ice.track.platform.notifications.application.internal.outboundservices.push.PushGateway;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.BroadcastToTechniciansCommand;

import java.util.Map;

/**
 * Pushes a general notice to the technicians' topic. The payload only names its kind,
 * {@code BROADCAST}, so the app shows it without looking for a notice in the inbox.
 */
@Service
public class TechnicianBroadcastCommandServiceImpl implements TechnicianBroadcastCommandService {

  /** Value of the {@code type} key of a broadcast push. */
  static final String BROADCAST_TYPE = "BROADCAST";

  private final PushGateway pushGateway;

  public TechnicianBroadcastCommandServiceImpl(PushGateway pushGateway) {
    this.pushGateway = pushGateway;
  }

  // inherited javadoc
  @Override
  public boolean handle(BroadcastToTechniciansCommand command) {
    return pushGateway.sendToTopic(
        TECHNICIANS_TOPIC, command.title(), command.body(), Map.of("type", BROADCAST_TYPE));
  }
}
