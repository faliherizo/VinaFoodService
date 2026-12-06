package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

/** Avancement d'une production : planifiée seulement, produite, puis servie (invariant du domaine ; libellés traduits). */
public enum EtatProduction {
    PREVU,
    PRODUIT,
    SERVI
}
