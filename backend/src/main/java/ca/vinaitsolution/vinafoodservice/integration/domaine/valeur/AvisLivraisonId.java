package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un avis de livraison reçu (VF-28). */
public record AvisLivraisonId(UUID valeur) {

    public AvisLivraisonId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
