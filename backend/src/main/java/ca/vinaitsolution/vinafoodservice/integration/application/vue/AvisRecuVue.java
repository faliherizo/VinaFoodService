package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Accusé rendu au fournisseur pour un avis reçu : identifiant, conforme ou non, nombre de constats non conformes, déjà reçu. */
public record AvisRecuVue(UUID id, boolean conforme, int ecarts, boolean dejaRecu) {

    public AvisRecuVue {
        Objects.requireNonNull(id, "id");
    }
}
