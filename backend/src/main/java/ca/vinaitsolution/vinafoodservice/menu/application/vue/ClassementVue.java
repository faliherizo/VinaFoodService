package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Classement d'un mets : ses familles d'aliments et sa version (ADR 0040). */
public record ClassementVue(UUID recetteId, Set<UUID> familles, long version) {

    public ClassementVue {
        Objects.requireNonNull(recetteId, "recetteId");
        familles = Set.copyOf(familles);
    }
}
