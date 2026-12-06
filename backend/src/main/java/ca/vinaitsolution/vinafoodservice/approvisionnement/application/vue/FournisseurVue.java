package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur : identifiant et nom de l'organisation partenaire. */
public record FournisseurVue(UUID id, String nom) {

    public FournisseurVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
