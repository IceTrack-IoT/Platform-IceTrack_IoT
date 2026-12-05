package pe.edu.upc.ice.track.platform.service.request.interfaces.acl;

import java.util.List;

/**
 * One page of the platform's requests, as published to the administrator.
 *
 * @param content       the requests of the page, newest first
 * @param totalElements the requests matching across every page
 */
public record PlatformServiceRequestPage(List<PlatformServiceRequest> content, long totalElements) {
}
