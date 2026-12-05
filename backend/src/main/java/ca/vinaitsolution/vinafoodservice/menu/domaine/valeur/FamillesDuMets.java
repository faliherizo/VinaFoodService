package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Set;

/** Familles d'aliments d'un mets (ADR 0119) : de 0 à {@value #MAXIMUM}. */
public record FamillesDuMets(Set<FamilleId> familles) {

    public static final int MAXIMUM = 5;
    public static final FamillesDuMets AUCUNE = new FamillesDuMets(Set.of());
    static final String TROP_NOMBREUSES = "menu.mets.familles-trop-nombreuses";

    public FamillesDuMets {
        Objects.requireNonNull(familles, "familles");
        familles = Set.copyOf(familles);
        if (familles.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("familles", TROP_NOMBREUSES);
        }
    }

    public boolean contient(FamilleId famille) {
        return familles.contains(famille);
    }
}
