package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port publié aux autres modules (VF-12) : les surplus du registre de production, pour leur congélation (EF-44). Identifiants en
 * texte : aucun type du domaine de production ne traverse la frontière ; vide pour un identifiant inconnu, mal formé ou d'un autre
 * tenant.
 */
public interface SurplusPublies {

    Optional<SurplusPublieVue> surplus(LocataireId locataire, String surplus);

    /** Surplus du site enregistrés au plus tard ce jour et encore utilisables ce jour, par date limite croissante, au plus {@code maximum}. */
    @LectureComposeeBornee(borne = "au plus « maximum » surplus (≤ 100) d'un site à un jour")
    List<SurplusPublieVue> utilisables(LocataireId locataire, String site, LocalDate jour, int maximum);
}
