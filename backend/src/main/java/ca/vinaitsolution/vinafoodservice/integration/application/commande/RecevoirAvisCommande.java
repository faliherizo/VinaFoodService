package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.SignatureAvisVue;

import java.util.Objects;
import java.util.Optional;

/** Avis de livraison reçu sur la route entrante : tenant, en-têtes d'authentification et corps brut (borné par l'API). */
public record RecevoirAvisCommande(Optional<String> locataire, SignatureAvisVue entetes, byte[] corps) {

    public RecevoirAvisCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(entetes, "entetes");
        Objects.requireNonNull(corps, "corps");
    }
}
