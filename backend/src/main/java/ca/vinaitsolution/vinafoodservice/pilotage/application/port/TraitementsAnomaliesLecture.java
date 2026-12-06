package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;

import java.util.Map;
import java.util.Set;

/** État de chaque anomalie selon son dernier traitement ; une clé sans traitement est absente (anomalie à examiner). */
public interface TraitementsAnomaliesLecture {

    /** Clés lues au plus par lecture. */
    int CLES_MAX = 20_000;

    /** @throws IllegalArgumentException au-delà de {@value #CLES_MAX} clés (jamais une lecture tronquée) */
    @LectureComposeeBornee(borne = "≤ 20 000 clés d'anomalie")
    Map<String, EtatAnomalie> etats(LocataireId locataire, Set<String> cles);
}
