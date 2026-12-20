package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant de la commande envoyée à laquelle un avis de livraison est rattaché (EF-41, VF-53). */
public record CommandeRattachee(UUID valeur) {

    public CommandeRattachee {
        Objects.requireNonNull(valeur, "valeur");
    }
}
