package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/**
 * Portions servies de chaque mets au site sur une période (couche anticorruption vers la production, VF-17) ; au-delà de la borne de
 * la production, refus explicite (422), jamais une lecture tronquée.
 */
public interface PortionsServiesMenu {

    @LectureComposeeBornee(borne = "25 000 lignes au plus, borne de la production")
    List<ServiceObserve> servies(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);
}
