package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.util.Optional;

/** Transferts intersites du tenant et leurs charges internes, en ajout seul pour les charges (ADR 0134). */
public interface TransfertRepository {

    /** Ajoute un transfert envoyé et ses lignes. */
    void ajouter(TransfertIntersite transfert);

    Optional<TransfertIntersite> charger(LocataireId locataire, TransfertId transfert);

    /**
     * Écrit le suivi et les lignes du transfert à la condition que sa version enregistrée soit encore {@code versionLue}, et ajoute
     * la charge interne d'une réception dans la même transaction.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(TransfertIntersite transfert, VersionAgregat versionLue, Optional<ChargeInterne> charge);
}
