package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Canaux courriel des avis par personne et plafond quotidien du tenant (VF-59, ADR 0186). */
public interface CanauxCourrielAvisRepository {

    /** Destinataires lus au plus par passage. */
    int DESTINATAIRES_MAX = 5_000;

    Optional<CanalCourrielAvis> charger(LocataireId locataire, String destinataire);

    /**
     * Canaux consentis de ces destinataires, verrouillés jusqu'à la fin de la transaction (deux passages concurrents ne dépassent pas
     * le plafond).
     *
     * @throws IllegalArgumentException au-delà de {@value #DESTINATAIRES_MAX} destinataires
     */
    List<CanalCourrielAvis> consentisPourEnvoi(LocataireId locataire, Set<String> destinataires);

    void enregistrer(CanalCourrielAvis canal);

    /** Plafond du tenant ; le plafond par défaut sans réglage. */
    PlafondCourrielsAvis plafond(LocataireId locataire);

    void fixerPlafond(LocataireId locataire, PlafondCourrielsAvis plafond, Acteur auteur, Instant le);
}
