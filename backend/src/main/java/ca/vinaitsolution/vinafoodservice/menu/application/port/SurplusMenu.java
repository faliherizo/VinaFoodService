package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/**
 * Surplus du site encore utilisables un jour (couche anticorruption vers la production, EF-48), par date limite croissante. Aucune
 * portée n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SurplusMenu {

    int MAXIMUM = 100;

    @LectureComposeeBornee(borne = "au plus 100 surplus d'un site à un jour")
    List<SurplusMenuVue> utilisables(LocataireId locataire, SiteId site, LocalDate jour);
}
