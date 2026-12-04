package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;
import java.util.Objects;

/** Préparation d'une version (EF-03) : cuisson, maintien de la qualité et étapes numérotées dans l'ordre (au plus {@value #ETAPES_MAX}). */
public record Preparation(Cuisson cuisson, MaintienQualite maintien, List<Etape> etapes) {

    public static final int ETAPES_MAX = 40;
    static final String TROP_D_ETAPES = "recette.etapes.trop-nombreuses";

    public Preparation {
        Objects.requireNonNull(cuisson, "cuisson");
        Objects.requireNonNull(maintien, "maintien");
        etapes = List.copyOf(etapes);
        if (etapes.size() > ETAPES_MAX) {
            throw ValidationEchouee.surLeChamp("etapes", TROP_D_ETAPES);
        }
    }
}
