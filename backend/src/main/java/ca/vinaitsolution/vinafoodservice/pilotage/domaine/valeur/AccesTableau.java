package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Ce que les permissions de l'utilisateur lui ouvrent (EF-60, ADR 0141) : au moins un indicateur sur au moins un site, les rapports
 * (lecture du pilotage et des coûts sur au moins un site), et ces rapports sur le tenant entier.
 */
public record AccesTableau(boolean litUnIndicateur, boolean litLesRapports, boolean litLeTenantEntier) {

    public static final AccesTableau AUCUN = new AccesTableau(false, false, false);
}
