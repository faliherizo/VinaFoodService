package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Pourquoi un ingrédient n'entre pas dans la valeur nutritive (ADR 0118). */
public enum CauseExclusion {
    /** La denrée ne déclare aucune valeur nutritive. */
    VALEURS_ABSENTES,
    /** L'ingrédient, ou la portion déclarée de sa denrée, ne se convertit pas en grammes. */
    MASSE_INCONNUE
}
