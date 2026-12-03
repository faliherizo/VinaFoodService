package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Comptes d'annuaire du tenant (ADR 0045) : un au plus par utilisateur. */
public interface CompteAnnuaireRepository {

    Optional<CompteAnnuaire> charger(LocataireId locataire, UtilisateurId utilisateur);

    /** Compte relu verrouillé jusqu'à la fin de l'unité de travail : des essais concurrents comptent chacun leur échec. */
    Optional<CompteAnnuaire> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur);

    /** Ajoute ou remplace le compte. */
    void enregistrer(CompteAnnuaire compte);
}
