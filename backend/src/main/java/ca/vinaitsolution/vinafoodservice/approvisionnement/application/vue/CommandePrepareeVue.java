package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Commande préparée : identifiant, numéro et version (0). */
public record CommandePrepareeVue(UUID id, String numero, long version) {

    public CommandePrepareeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
    }
}
