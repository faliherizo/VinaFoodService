package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;

import java.util.Objects;

/** Premier code de l'application d'authentification : active le second facteur. Jamais journalisée (porte un code). */
public record ConfirmerEnrolementCommande(LocataireId locataire, SujetUtilisateur sujet, CodeVerification code, Reauthentification preuve) {

    public ConfirmerEnrolementCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(preuve, "preuve");
    }
}
