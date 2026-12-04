package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Ustensile de service qui mesure la portion (EF-06), et leur nombre par portion (« 1 louche n° 6 ») : 1 à {@value #MAXIMUM}. */
public record UstensileService(UstensileId ustensile, int nombre) {

    public static final int MAXIMUM = 20;
    static final String NOMBRE_INVALIDE = "recette.ustensile.nombre-invalide";

    public UstensileService {
        Objects.requireNonNull(ustensile, "ustensile");
        if (nombre < 1 || nombre > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("ustensiles", NOMBRE_INVALIDE);
        }
    }
}
