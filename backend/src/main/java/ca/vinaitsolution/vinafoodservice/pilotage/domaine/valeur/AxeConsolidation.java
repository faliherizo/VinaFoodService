package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Axes de consolidation d'un rapport (EF-14) : invariants du domaine ; les recettes, menus, sites et prestataires consolidés sont des
 * données du tenant. Le « menu » est le repas servi (type de repas du tenant). L'organisation est le donneur d'ordre entier : elle
 * n'est consolidée que pour qui lit tous les sites du tenant.
 */
public enum AxeConsolidation {
    RECETTE,
    MENU,
    SITE,
    PRESTATAIRE,
    ORGANISATION;

    public boolean exigeLeTenantEntier() {
        return this == ORGANISATION;
    }
}
