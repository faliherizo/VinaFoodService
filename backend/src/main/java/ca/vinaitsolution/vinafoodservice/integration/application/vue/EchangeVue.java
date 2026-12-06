package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Entrée du journal des échanges : résumé seulement (ni contenu, ni secret, ni en-tête). */
public record EchangeVue(UUID id, UUID fournisseur, String type, String resultat, Instant le, long dureeMillisecondes, int volume,
                         int quarantaine, Optional<String> code, Optional<String> reference) {

    public EchangeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(reference, "reference");
    }
}
