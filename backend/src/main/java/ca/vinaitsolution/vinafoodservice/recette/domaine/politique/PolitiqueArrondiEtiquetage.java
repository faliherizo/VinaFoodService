package ca.vinaitsolution.vinafoodservice.recette.domaine.politique;

import java.math.BigDecimal;

/**
 * Stratégie d'arrondi de l'étiquette nutritionnelle (ADR 0104, 0118) : la valeur affichée d'un nutriment. Une autre norme
 * s'ajoute par une implémentation de plus ; son code est publié avec la valeur nutritive.
 */
public interface PolitiqueArrondiEtiquetage {

    /** Code stable de la norme (ex. {@code SANTE_CANADA}). */
    String reference();

    /** Valeur arrondie pour l'étiquette ; un nutriment que la norme ne connaît pas garde sa valeur. */
    BigDecimal arrondir(String nutriment, BigDecimal valeur);
}
