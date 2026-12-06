package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur du tenant qui peut recevoir un connecteur : identifiant, code et nom. */
public record FournisseurConnectableVue(UUID id, String code, String nom) {

    public FournisseurConnectableVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
