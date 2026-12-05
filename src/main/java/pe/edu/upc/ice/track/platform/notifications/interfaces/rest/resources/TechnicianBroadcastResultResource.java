package pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Outbound resource of a broadcast: the topic it was pushed to and whether the push provider took it.
 *
 * @param topic    the topic the notice was pushed to
 * @param accepted whether the push provider accepted the notice
 */
@Schema(name = "TechnicianBroadcastResponse", description = "Outcome of a broadcast to the technicians",
    example = "{\"topic\": \"role_technician_role\", \"accepted\": true}")
public record TechnicianBroadcastResultResource(
    @Schema(description = "Topic the notice was pushed to", example = "role_technician_role")
    String topic,

    @Schema(description = "Whether the push provider accepted the notice", example = "true")
    boolean accepted) {
}
