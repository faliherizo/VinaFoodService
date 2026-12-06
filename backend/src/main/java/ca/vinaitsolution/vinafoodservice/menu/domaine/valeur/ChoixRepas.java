package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Choix d'un repas (EF-18) : de 0 à {@value #MAXIMUM} mets distincts, dans l'ordre où ils sont servis ; vide, le repas est effacé. */
public record ChoixRepas(List<RecetteId> mets) {

    public static final int MAXIMUM = 8;
    static final String TROP_NOMBREUX = "menu.repas.choix-trop-nombreux";
    static final String EN_DOUBLE = "menu.repas.choix-en-double";
    static final String CHAMP = "choix";

    public ChoixRepas {
        Objects.requireNonNull(mets, "mets");
        mets = List.copyOf(mets);
        if (mets.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, TROP_NOMBREUX);
        }
        if (new HashSet<>(mets).size() < mets.size()) {
            throw ValidationEchouee.surLeChamp(CHAMP, EN_DOUBLE);
        }
    }

    public boolean estVide() {
        return mets.isEmpty();
    }
}
