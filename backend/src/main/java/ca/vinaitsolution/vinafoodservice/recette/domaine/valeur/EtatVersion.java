package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Cycle de vie d'une version de recette (ADR 0113) : seul le brouillon se modifie ; active puis remplacée, elle ne change plus. */
public enum EtatVersion {
    BROUILLON,
    ACTIVE,
    REMPLACEE
}
