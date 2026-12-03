package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;

import java.util.Objects;

/** La personne connectée, depuis le réseau de l'établissement et son mot de passe ressaisi, commence l'enrôlement de son second facteur. */
public record DemarrerEnrolementCommande(LocataireId locataire, SujetUtilisateur sujet, Reauthentification preuve) {

    public DemarrerEnrolementCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(preuve, "preuve");
    }
}
