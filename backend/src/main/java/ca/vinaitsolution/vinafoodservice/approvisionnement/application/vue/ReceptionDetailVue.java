package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Commande envoyée et sa réception, si elle est commencée (EF-39 à EF-41). */
public record ReceptionDetailVue(CommandeDetailVue commande, Optional<ReceptionVue> reception) {

    public ReceptionDetailVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(reception, "reception");
    }
}
