package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Mets du bottin vu par les recommandations (VF-19) : nom, type de plat (absent : non typé) et denrées de sa composition prévue. */
public record MetsComposeVue(UUID id, String nom, UUID typePlatId, Set<UUID> denrees) {

    public MetsComposeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        denrees = Set.copyOf(denrees);
    }
}
