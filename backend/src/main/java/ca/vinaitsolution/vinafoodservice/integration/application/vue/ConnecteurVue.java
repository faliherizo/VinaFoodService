package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Connecteur tel que l'affiche le tableau de bord (VF-28) : son réglage (sans aucun secret : seulement le nom de sa référence) et sa santé
 * (dernier succès, dernier échec et son code, échecs consécutifs, disjoncteur, prochain tirage, lignes en quarantaine du dernier tirage).
 */
public record ConnecteurVue(UUID fournisseur, Reglage reglage, Sante sante, long version) {

    /** Stratégie, adresse, nom du secret, échanges assurés, fréquence et activation. */
    public record Reglage(String protocole, Optional<String> adresse, Optional<String> secret, List<String> capacites, int frequenceHeures,
                          boolean actif) {

        public Reglage {
            Objects.requireNonNull(protocole, "protocole");
            Objects.requireNonNull(adresse, "adresse");
            Objects.requireNonNull(secret, "secret");
            capacites = List.copyOf(capacites);
        }
    }

    /** Santé lue du dernier état et du journal. */
    public record Sante(Optional<Instant> dernierSucces, Optional<Instant> dernierEchec, Optional<String> dernierCode, int echecsConsecutifs,
                        Optional<Instant> ouvertJusqua, Optional<Instant> prochainTirage, int quarantaine) {

        public Sante {
            Objects.requireNonNull(dernierSucces, "dernierSucces");
            Objects.requireNonNull(dernierEchec, "dernierEchec");
            Objects.requireNonNull(dernierCode, "dernierCode");
            Objects.requireNonNull(ouvertJusqua, "ouvertJusqua");
            Objects.requireNonNull(prochainTirage, "prochainTirage");
        }
    }

    public ConnecteurVue {
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(sante, "sante");
    }
}
