package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ProductionObserveeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;

/**
 * Portions servies et portions perdues de chaque mets d'un site sur une fenêtre de jours (couche anticorruption vers le port publié
 * {@code ProductionPubliee} de la production, VF-13, VF-24) : ce qui fonde les pertes attendues d'une simulation.
 *
 * <p>Au-delà de la borne du port publié, la lecture est refusée (422), jamais tronquée.</p>
 */
public interface PertesMenu {

    @LectureComposeeBornee(borne = "un site, une fenêtre de 56 jours ; au plus 20 000 agrégats lus")
    Map<RecetteId, ProductionObserveeVue> observees(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);
}
