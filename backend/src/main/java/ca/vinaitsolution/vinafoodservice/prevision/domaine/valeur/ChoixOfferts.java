package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Types de plat offerts ensemble à un repas (EF-23 : la popularité d'un choix dépend de la présence des autres) : de 1 à
 * {@value #MAXIMUM} types, ordonnés par identifiant. Deux repas qui offrent les mêmes types ont la même configuration.
 */
public record ChoixOfferts(SortedSet<TypePlatId> types) {

    public static final int MAXIMUM = 8;
    public static final String INVALIDE = "prevision.popularite.types-trop-nombreux";

    public ChoixOfferts {
        if (types == null || types.isEmpty() || types.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("typesPlat", INVALIDE);
        }
        types = Collections.unmodifiableSortedSet(new TreeSet<>(types));
    }

    public static ChoixOfferts de(Set<TypePlatId> types) {
        return new ChoixOfferts(types == null ? null : new TreeSet<>(types));
    }

    /** Types dans leur ordre. */
    public List<TypePlatId> liste() {
        return List.copyOf(types);
    }
}
