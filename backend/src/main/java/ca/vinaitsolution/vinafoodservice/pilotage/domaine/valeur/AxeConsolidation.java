package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Axes de consolidation d'un rapport (EF-14) : invariants du domaine ; les recettes, menus, sites, prestataires, fournisseurs et
 * familles d'aliments consolidés sont des données du tenant. Le « menu » est le repas servi (type de repas du tenant) ; la
 * « recette » est l'objet du fait : mets servi, objet perdu ou denrée achetée. La famille d'aliments est la catégorie de la denrée
 * au catalogue. L'organisation est le donneur d'ordre entier : elle n'est consolidée que pour qui lit tous les sites du tenant. La
 * cause et la catégorie d'une perte sont les valeurs des catalogues que le tenant a désignés pour la production (VF-98).
 */
public enum AxeConsolidation {
    RECETTE,
    MENU,
    SITE,
    PRESTATAIRE,
    ORGANISATION,
    FOURNISSEUR,
    FAMILLE,
    CAUSE,
    CATEGORIE;

    public boolean exigeLeTenantEntier() {
        return this == ORGANISATION;
    }
}
