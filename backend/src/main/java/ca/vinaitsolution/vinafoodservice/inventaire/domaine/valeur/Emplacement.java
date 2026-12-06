package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Emplacement d'un produit congelé (EF-44) : le lieu de stockage du site, son nom au moment de l'inscription, et une précision libre
 * (« tablette 3 », ≤ 60 caractères).
 */
public record Emplacement(LieuId lieu, String nomLieu, Optional<String> precision) {

    public static final int PRECISION_MAX = 60;
    public static final String PRECISION_TROP_LONGUE = "inventaire.emplacement.trop-long";

    /** @throws ValidationEchouee sur {@code precision} au-delà de 60 caractères */
    public Emplacement {
        Objects.requireNonNull(lieu, "lieu");
        Objects.requireNonNull(nomLieu, "nomLieu");
        precision = Objects.requireNonNull(precision, "precision").map(String::strip).filter(texte -> !texte.isEmpty());
        if (precision.map(String::length).orElse(0) > PRECISION_MAX) {
            throw ValidationEchouee.surLeChamp("precision", PRECISION_TROP_LONGUE);
        }
    }
}
