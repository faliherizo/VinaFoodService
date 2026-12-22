package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LectureAvis;

import java.time.Instant;
import java.util.List;

/** Avis d'alertes du tenant (VF-50, ADR 0178) : un seul par alerte et par destinataire ; seule la lecture se modifie. */
public interface AvisAlertesRepository {

    /** Ajoute les avis dont l'alerte n'a pas encore été avisée à ce destinataire ; rend les avis ajoutés. */
    List<AvisAlerte> emettre(LocataireId locataire, List<AvisAlerte> avis);

    /**
     * Marque lu l'avis de ce destinataire, en gardant l'instant de la première lecture : {@link LectureAvis#LU} au passage de non lu
     * à lu, {@link LectureAvis#DEJA_LU} sinon, {@link LectureAvis#INTROUVABLE} s'il est inconnu ou d'une autre personne.
     */
    LectureAvis marquerLu(LocataireId locataire, AvisAlerteId avis, String destinataire, Instant le);
}
