package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Surplus du registre de production (couche anticorruption vers le port publié de production). */
public interface SurplusInventaire {

    /** Au plus ce nombre de surplus utilisables par site et par jour. */
    int MAXIMUM_UTILISABLES = 100;

    /** Le surplus du tenant ; vide s'il est inconnu. */
    Optional<SurplusInventaireVue> surplus(LocataireId locataire, SurplusId surplus);

    /** Surplus du site encore utilisables ce jour, par date limite croissante. */
    @LectureComposeeBornee(borne = "100 surplus utilisables d'un site à un jour")
    List<SurplusInventaireVue> utilisables(LocataireId locataire, SiteId site, LocalDate jour);
}
