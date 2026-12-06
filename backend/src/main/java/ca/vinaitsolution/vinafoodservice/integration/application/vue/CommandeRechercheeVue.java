package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Commande cherchée par un avis de livraison : celle de ce numéro, envoyée à ce fournisseur. */
public record CommandeRechercheeVue(UUID fournisseur, String numero) {

    public CommandeRechercheeVue {
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(numero, "numero");
    }
}
