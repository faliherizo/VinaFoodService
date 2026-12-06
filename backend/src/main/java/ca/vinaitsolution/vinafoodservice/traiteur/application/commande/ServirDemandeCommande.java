package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Objects;

/** Le chef déclare servie une demande acceptée : sa proposition sort de l'inventaire. */
public record ServirDemandeCommande(LocataireId locataire, Acteur chef, DemandeId demande) {

    public ServirDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(chef, "chef");
        Objects.requireNonNull(demande, "demande");
    }
}
