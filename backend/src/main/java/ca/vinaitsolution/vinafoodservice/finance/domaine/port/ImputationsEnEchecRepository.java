package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * File de reprise des imputations budgétaires en échec (VF-41, ADR 0169). Un fait (source et identifiant) n'y figure qu'une fois :
 * consigner un fait déjà présent le remet en attente sous son identifiant d'origine.
 */
public interface ImputationsEnEchecRepository {

    /** Consigne le premier échec d'un fait, ou remet en attente le fait déjà consigné. */
    void consigner(ImputationEnEchec imputation);

    Optional<ImputationEnEchec> charger(LocataireId locataire, ImputationEnEchecId id);

    void enregistrer(ImputationEnEchec imputation);

    /**
     * Imputations en attente dont l'essai est dû, au plus {@code limite}, réservées pour la durée du bail (leur prochain essai est
     * repoussé d'autant) : deux passages concurrents ne rejouent pas la même.
     */
    List<ImputationEnEchec> reserverDues(LocataireId locataire, Instant maintenant, Duration bail, int limite);
}
