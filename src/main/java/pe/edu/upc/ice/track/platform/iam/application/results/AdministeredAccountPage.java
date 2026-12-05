package pe.edu.upc.ice.track.platform.iam.application.results;

import java.util.List;

/**
 * One page of the accounts the administrator lists.
 *
 * @param items         the accounts of the page, by username
 * @param totalElements the accounts matching across every page
 * @param page          the zero-based page index
 * @param size          the page size asked for
 */
public record AdministeredAccountPage(List<AdministeredAccount> items, long totalElements, int page, int size) {
}
