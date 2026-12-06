package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Mets vu par les recommandations (ADR 0143) : son type de plat et les denrées de sa composition prévue. */
public record MetsConnu(RecetteId id, Optional<TypePlatId> type, Set<UUID> denrees) {

    public MetsConnu {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        denrees = Set.copyOf(denrees);
    }

    public boolean estDuType(TypePlatId autre) {
        return type.filter(autre::equals).isPresent();
    }
}
