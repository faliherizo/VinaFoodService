package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.Set;

/**
 * Un repas daté et les types de plat qu'il offre ensemble (VF-42, ADR 0170) : ce que la popularité observée estime (EF-23 : la
 * popularité d'un type dépend des autres choix offerts).
 */
public record TypesOffertsAuRepas(RepasDate repas, Set<TypePlatId> types) {

    public TypesOffertsAuRepas {
        Objects.requireNonNull(repas, "repas");
        types = Set.copyOf(types);
    }
}
