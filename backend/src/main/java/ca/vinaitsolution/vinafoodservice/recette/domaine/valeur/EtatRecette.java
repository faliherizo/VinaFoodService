package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Optional;

/** État d'une recette dans le bottin, déduit de ses versions. */
public enum EtatRecette {
    /** Une version active, sans brouillon. */
    ACTIVE,
    /** Une version active et un brouillon proposé. */
    PROPOSEE,
    /** Aucune version active : la recette n'est pas encore servie. */
    BROUILLON;

    public static EtatRecette de(Optional<Integer> versionActive, Optional<Integer> versionBrouillon) {
        if (versionActive.isEmpty()) {
            return BROUILLON;
        }
        return versionBrouillon.isPresent() ? PROPOSEE : ACTIVE;
    }
}
