package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Imputation de la file de reprise, telle que l'écran des budgets la montre (VF-41) : genre (ACHAT ou ECRITURES), source et
 * identifiant du fait, référence lisible (numéro de facture, de transfert ou de demande ; absente pour une commande ou une réception),
 * état, nombre d'échecs, prochain essai, code du dernier échec, consignation et reprise.
 */
public record ImputationEnEchecVue(UUID id, Fait fait, Suivi suivi) {

    /** Genre, source, identifiant et référence du fait. */
    public record Fait(String genre, String source, UUID id, Optional<String> reference) {

        public Fait {
            Objects.requireNonNull(genre, "genre");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(reference, "reference");
        }
    }

    /** État, échecs, prochain essai, dernier code, consignation et reprise. */
    public record Suivi(String etat, int essais, Optional<Instant> prochainEssai, String dernierCode, Instant consigneeLe,
                        Optional<Instant> repriseLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(prochainEssai, "prochainEssai");
            Objects.requireNonNull(dernierCode, "dernierCode");
            Objects.requireNonNull(consigneeLe, "consigneeLe");
            Objects.requireNonNull(repriseLe, "repriseLe");
        }
    }

    public ImputationEnEchecVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fait, "fait");
        Objects.requireNonNull(suivi, "suivi");
    }
}
