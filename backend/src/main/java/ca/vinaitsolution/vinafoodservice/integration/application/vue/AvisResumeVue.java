package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Avis de livraison dans une liste : numéro, fournisseur, commande, site, réception et nombre de lignes annoncées. */
public record AvisResumeVue(UUID id, String numero, UUID fournisseur, Commande commande, Instant recuLe, int lignes) {

    /** Commande annoncée et son site. */
    public record Commande(UUID id, String numero, UUID site) {

        public Commande {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(site, "site");
        }
    }

    public AvisResumeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(recuLe, "recuLe");
    }
}
