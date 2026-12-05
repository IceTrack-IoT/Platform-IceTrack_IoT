package pe.edu.upc.ice.track.platform.notifications.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Inbound resource of a general notice pushed to every technician. */
@Schema(
    name = "TechnicianBroadcastRequest",
    description = "A general notice, without personal data, pushed to every technician's device",
    example = "{\"title\": \"Scheduled maintenance\", \"body\": \"IceTrack will be unavailable on Sunday from 2:00 to 3:00.\"}"
)
public record TechnicianBroadcastResource(
    @NotBlank(message = "{validation.not-blank}")
    @Size(max = 65, message = "{validation.size.max}")
    @Schema(description = "Title of the notice", example = "Scheduled maintenance", maxLength = 65)
    String title,

    @NotBlank(message = "{validation.not-blank}")
    @Size(max = 240, message = "{validation.size.max}")
    @Schema(description = "Text of the notice; never personal data", example = "IceTrack will be unavailable on "
        + "Sunday from 2:00 to 3:00.", maxLength = 240)
    String body) {
}
