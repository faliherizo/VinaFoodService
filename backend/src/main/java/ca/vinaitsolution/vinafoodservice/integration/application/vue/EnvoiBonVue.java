package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** État d'envoi d'un bon par API, consultable (EF-37) : commande, fournisseur, état, essais, prochain essai, dernier code, accusé. */
public record EnvoiBonVue(UUID id, UUID fournisseur, UUID commande, String numeroCommande, Suivi suivi) {

    /** État et essais. */
    public record Suivi(String etat, int essais, Optional<Instant> prochainEssai, Optional<String> dernierCode, Instant programmeLe,
                        Optional<Instant> envoyeLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(prochainEssai, "prochainEssai");
            Objects.requireNonNull(dernierCode, "dernierCode");
            Objects.requireNonNull(programmeLe, "programmeLe");
            Objects.requireNonNull(envoyeLe, "envoyeLe");
        }
    }

    public EnvoiBonVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(numeroCommande, "numeroCommande");
        Objects.requireNonNull(suivi, "suivi");
    }
}
