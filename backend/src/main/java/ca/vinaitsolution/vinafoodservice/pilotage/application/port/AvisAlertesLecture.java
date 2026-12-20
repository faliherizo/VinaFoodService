package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;

import java.util.Set;

/** Lecture des avis d'alertes d'un destinataire (VF-50). */
public interface AvisAlertesLecture {

    /** Clés lues au plus par recherche des alertes déjà avisées. */
    int CLES_MAX = AccusesAlertesLecture.CLES_MAX;

    /** Avis du destinataire, du plus récent au plus ancien. */
    Page<AvisAlerte> avis(LocataireId locataire, String destinataire, Pagination pagination);

    @LectureComposeeBornee(borne = "un compte")
    long nonLus(LocataireId locataire, String destinataire);

    /**
     * Clés, parmi celles demandées, déjà avisées à ce destinataire.
     *
     * @throws IllegalArgumentException au-delà de {@value #CLES_MAX} clés
     */
    @LectureComposeeBornee(borne = "≤ 20 000 clés d'alerte")
    Set<String> avisees(LocataireId locataire, String destinataire, Set<String> cles);
}
