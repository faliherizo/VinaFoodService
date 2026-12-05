package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Mets du bottin, ses familles d'aliments et la version de son classement (0 : jamais classé). */
public record MetsClasseVue(MetsVue mets, Set<UUID> familles, long version) {

    public MetsClasseVue {
        Objects.requireNonNull(mets, "mets");
        familles = Set.copyOf(familles);
    }
}
