package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;

import java.util.Objects;

/** Retrait d'un facteur déclaré (VF-16, CA-4). */
public record RetirerFacteurCommande(LocataireId locataire, FacteurId facteur) {

    public RetirerFacteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(facteur, "facteur");
    }
}
