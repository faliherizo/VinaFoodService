package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Site : identifiant et nom. */
public record SiteVue(UUID id, String nom) {

    public SiteVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
