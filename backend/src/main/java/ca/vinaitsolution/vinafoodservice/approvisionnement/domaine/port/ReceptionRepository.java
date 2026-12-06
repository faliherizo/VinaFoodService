package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/**
 * Réceptions du tenant (écriture ; les lectures passent par {@code ReceptionLecture}, ADR 0003). Les constats et la demande de
 * remboursement sont en ajout seul : seul l'en-tête suit sa version.
 */
public interface ReceptionRepository {

    /**
     * Enregistre une réception commencée.
     *
     * @throws ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionDejaCommencee si la commande en a déjà une
     */
    void ajouter(Reception reception);

    /** La réception d'une commande, ses articles attendus et ses derniers constats ; vide si inconnue ou d'un autre tenant. */
    Optional<Reception> charger(LocataireId locataire, CommandeId commande);

    /**
     * Ajoute les nouveaux constats, l'attestation et la demande de remboursement si la version en base est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, nommant l'auteur courant
     */
    void enregistrer(Reception reception, VersionAgregat versionLue);
}
