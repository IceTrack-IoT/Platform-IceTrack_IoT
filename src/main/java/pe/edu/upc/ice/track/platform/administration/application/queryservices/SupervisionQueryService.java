package pe.edu.upc.ice.track.platform.administration.application.queryservices;

import pe.edu.upc.ice.track.platform.administration.application.results.PlatformSummary;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedAlert;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedEquipment;
import pe.edu.upc.ice.track.platform.administration.application.results.SupervisedServiceRequestPage;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetPlatformSummaryQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedAlertsQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedEquipmentQuery;
import pe.edu.upc.ice.track.platform.administration.domain.model.queries.GetSupervisedServiceRequestsQuery;

import java.util.List;

/** Application contract for the administrator's view of the whole platform. */
public interface SupervisionQueryService {

  PlatformSummary handle(GetPlatformSummaryQuery query);

  /**
   * @param query the text to search
   * @return every matching unit, by name
   */
  List<SupervisedEquipment> handle(GetSupervisedEquipmentQuery query);

  /**
   * @param query the query
   * @return every active alert, most recently opened first
   */
  List<SupervisedAlert> handle(GetSupervisedAlertsQuery query);

  /**
   * @param query the statuses and the page
   * @return the page of requests, newest first
   */
  SupervisedServiceRequestPage handle(GetSupervisedServiceRequestsQuery query);
}
