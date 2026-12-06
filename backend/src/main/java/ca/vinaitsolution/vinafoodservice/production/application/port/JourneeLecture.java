package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/** Projection des productions d'un site pour un jour (VF-13). */
public interface JourneeLecture {

    /** Productions du jour, par type de repas puis nom du mets. */
    @LectureComposeeBornee(borne = "un site, un jour : au plus 1 000 productions (8 repas × 30 mets en pratique)")
    List<ProductionVue> productions(LocataireId locataire, SiteId site, LocalDate jour);
}
