package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusReemployableVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié au menu (VF-19) : les surplus du registre encore utilisables, avec la recette de leur mets, pour en proposer le réemploi
 * (EF-48). Identifiants en texte : aucun type du domaine de production ne traverse la frontière ; vide pour un site mal formé. Aucune
 * portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SurplusReemployables {

    /** Surplus du site enregistrés au plus tard ce jour et encore utilisables ce jour, par date limite croissante, au plus {@code maximum}. */
    @LectureComposeeBornee(borne = "au plus « maximum » surplus (≤ 100) d'un site à un jour")
    List<SurplusReemployableVue> reemployables(LocataireId locataire, String site, LocalDate jour, int maximum);
}
