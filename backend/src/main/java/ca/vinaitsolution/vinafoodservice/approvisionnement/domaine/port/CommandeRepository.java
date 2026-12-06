package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Commandes du tenant (écriture ; les lectures passent par {@code CommandeLecture}, ADR 0003). */
public interface CommandeRepository {

    /** Enregistre une commande préparée, ses lignes comprises. */
    void ajouter(CommandeFournisseur commande);

    /** Vide pour une commande inconnue ou d'un autre tenant ; lignes comprises. */
    Optional<CommandeFournisseur> charger(LocataireId locataire, CommandeId commande);

    /**
     * Enregistre l'état, le suivi et les quantités commandées si la version en base est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, nommant l'auteur courant
     */
    void enregistrer(CommandeFournisseur commande, VersionAgregat versionLue);
}
