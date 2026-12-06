package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.util.Map;
import java.util.Set;

/** État de chaque alerte selon son dernier accusé ; une clé sans accusé est absente (alerte nouvelle). */
public interface AccusesAlertesLecture {

    /** Clés lues au plus par lecture. */
    int CLES_MAX = 20_000;

    /** @throws IllegalArgumentException au-delà de {@value #CLES_MAX} clés (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 20 000 clés d'alerte")
    Map<String, EtatAlerte> etats(LocataireId locataire, Set<String> cles);
}
