package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Mets du bottin vu du menu : une recette qui a une version active, son nom et son type de plat. */
public record MetsVue(UUID id, String nom, UUID typePlatId) {

    public MetsVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
