package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/** L'administrateur des accès retire le second facteur d'un utilisateur (appareil perdu) : il devra s'enrôler de nouveau. */
public record ReinitialiserSecondFacteurCommande(LocataireId locataire, UtilisateurId utilisateur, Acteur auteur) {

    public ReinitialiserSecondFacteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(auteur, "auteur");
    }
}
