package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Comptes locaux du tenant (ADR 0039) : un au plus par utilisateur. */
public interface CompteLocalRepository {

    Optional<CompteLocal> charger(LocataireId locataire, UtilisateurId utilisateur);

    /**
     * Compte relu pour être modifié, verrouillé jusqu'à la fin de l'unité de travail en cours : deux vérifications concurrentes ne
     * peuvent ni perdre un échec ni réécrire un mot de passe redéfini entre-temps.
     */
    Optional<CompteLocal> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur);

    /** Ajoute ou remplace le compte de l'utilisateur. */
    void enregistrer(CompteLocal compte);
}
