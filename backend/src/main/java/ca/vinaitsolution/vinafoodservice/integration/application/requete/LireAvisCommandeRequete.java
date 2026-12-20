package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;

import java.util.Objects;

/** Avis de livraison le plus récent d'une commande, comparé à elle (VF-53). */
public record LireAvisCommandeRequete(LocataireId locataire, CommandeRattachee commande) {

    public LireAvisCommandeRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
    }
}
