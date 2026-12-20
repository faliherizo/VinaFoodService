package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql;

/**
 * Requêtes natives paramétrées des lots et du registre de congélation (VF-12 ; ADR 0132, ADR 0133), sans concaténation de valeur.
 * Les quatre tables sont en ajout seul : aucune requête ne modifie ni ne supprime.
 */
public final class LotsSql {

    public static final String AJOUT_LOT = "INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, "
            + "peremption, lieu_id, congele_le, parent_id, cree_par, cree_le) VALUES (:locataire, :id, :site, :denree, :unite, :numero, "
            + ":peremption, :lieu, :congeleLe, :parent, :par, :le)";

    /** L'identifiant d'une imputation est tiré par la base : aucune lecture ne le désigne. */
    public static final String AJOUT_IMPUTATION = "INSERT INTO inventaire.imputation_lot (locataire_id, lot_id, quantite, raison, "
            + "mouvement_id, auteur, survenu_le) VALUES (:locataire, :lot, :quantite, :raison, :mouvement, :auteur, :le)";

    public static final String LOT = "SELECT id, site_id, denree_id, unite_id, numero, peremption, lieu_id, congele_le, parent_id, "
            + "cree_par, cree_le FROM inventaire.lot WHERE locataire_id = :locataire AND id = :id";

    public static final String RESTANT = "SELECT COALESCE(SUM(quantite), 0) FROM inventaire.imputation_lot "
            + "WHERE locataire_id = :locataire AND lot_id = :lot";

    public static final String SOLDES = "SELECT l.id, l.peremption, l.cree_le, SUM(i.quantite) AS restant FROM inventaire.lot l "
            + "JOIN inventaire.imputation_lot i ON i.locataire_id = l.locataire_id AND i.lot_id = l.id "
            + "WHERE l.locataire_id = :locataire AND l.site_id = :site AND l.denree_id = :denree "
            + "GROUP BY l.id, l.peremption, l.cree_le HAVING SUM(i.quantite) > 0";

    private static final String LOTS_EN_STOCK = " FROM (SELECT l.id, l.denree_id, l.unite_id, l.numero, l.peremption, l.lieu_id, "
            + "l.congele_le, l.cree_le, SUM(i.quantite) AS restant FROM inventaire.lot l JOIN inventaire.imputation_lot i "
            + "ON i.locataire_id = l.locataire_id AND i.lot_id = l.id WHERE l.locataire_id = :locataire AND l.site_id = :site "
            + "AND (CAST(:denree AS uuid) IS NULL OR l.denree_id = :denree) "
            + "AND (CAST(:horizon AS date) IS NULL OR l.peremption <= :horizon) "
            + "AND (CAST(:numero AS varchar) IS NULL OR strpos(upper(l.numero), upper(CAST(:numero AS varchar))) > 0) "
            + "GROUP BY l.locataire_id, l.id HAVING SUM(i.quantite) > 0) lots";

    public static final String LOTS = "SELECT id, denree_id, unite_id, numero, peremption, lieu_id, congele_le, cree_le, restant"
            + LOTS_EN_STOCK + " ORDER BY peremption ASC NULLS LAST, cree_le, id LIMIT :taille OFFSET :decalage";

    public static final String COMPTE_LOTS = "SELECT COUNT(*)" + LOTS_EN_STOCK;

    /**
     * Lots en stock de plusieurs sites dont la péremption tombe au plus tard à l'horizon (VF-34b, ADR 0163) : par site, les
     * {@code :parSite} premiers périmés, en une requête.
     */
    public static final String LOTS_A_ECHEANCE_DES_SITES = "SELECT site_id, id, denree_id, unite_id, numero, peremption, lieu_id, "
            + "congele_le, cree_le, restant FROM (SELECT lots.*, ROW_NUMBER() OVER (PARTITION BY site_id ORDER BY peremption, cree_le, "
            + "id) AS rang FROM (SELECT l.site_id, l.id, l.denree_id, l.unite_id, l.numero, l.peremption, l.lieu_id, l.congele_le, "
            + "l.cree_le, SUM(i.quantite) AS restant FROM inventaire.lot l JOIN inventaire.imputation_lot i "
            + "ON i.locataire_id = l.locataire_id AND i.lot_id = l.id WHERE l.locataire_id = :locataire AND l.site_id IN (:sites) "
            + "AND l.peremption <= :horizon GROUP BY l.locataire_id, l.id HAVING SUM(i.quantite) > 0) lots) classes "
            + "WHERE rang <= :parSite ORDER BY site_id, rang";

    public static final String AJOUT_CONGELATION = "INSERT INTO inventaire.congelation (locataire_id, id, site_id, type_produit, "
            + "nom_produit, denree_id, lot_id, surplus_id, quantite, unite_id, congele_le, duree_id, duree_code, lieu_id, nom_lieu, "
            + "precision_emplacement, utiliser_au_plus_tard, auteur, enregistre_le) VALUES (:locataire, :id, :site, :type, :nom, "
            + ":denree, :lot, :surplus, :quantite, :unite, :congeleLe, :duree, :dureeCode, :lieu, :nomLieu, :precision, :limite, "
            + ":auteur, :le)";

    public static final String AJOUT_RETRAIT = "INSERT INTO inventaire.retrait_congelation (locataire_id, id, congelation_id, quantite, "
            + "auteur, retire_le) VALUES (:locataire, :id, :congelation, :quantite, :auteur, :le)";

    private static final String COLONNES_CONGELATION = "c.id, c.site_id, c.type_produit, c.nom_produit, c.denree_id, c.lot_id, "
            + "c.surplus_id, c.quantite, c.unite_id, c.congele_le, c.duree_id, c.duree_code, c.lieu_id, c.nom_lieu, "
            + "c.precision_emplacement, c.utiliser_au_plus_tard, c.auteur, c.enregistre_le";

    public static final String CONGELATION = "SELECT " + COLONNES_CONGELATION + " FROM inventaire.congelation c "
            + "WHERE c.locataire_id = :locataire AND c.id = :id";

    public static final String RETIRE = "SELECT COALESCE(SUM(quantite), 0) FROM inventaire.retrait_congelation "
            + "WHERE locataire_id = :locataire AND congelation_id = :congelation";

    public static final String CONGELE_DU_SURPLUS = "SELECT COALESCE(SUM(quantite), 0) FROM inventaire.congelation "
            + "WHERE locataire_id = :locataire AND surplus_id = :surplus";

    /** Restant : celui du lot congelé pour une denrée ; la quantité moins les retraits pour un surplus. */
    private static final String INSCRIPTIONS = " FROM (SELECT " + COLONNES_CONGELATION + ", l.numero AS numero_lot, "
            + "CASE WHEN c.type_produit = 'DENREE' THEN (SELECT COALESCE(SUM(i.quantite), 0) FROM inventaire.imputation_lot i "
            + "WHERE i.locataire_id = c.locataire_id AND i.lot_id = c.lot_id) ELSE c.quantite - (SELECT COALESCE(SUM(r.quantite), 0) "
            + "FROM inventaire.retrait_congelation r WHERE r.locataire_id = c.locataire_id AND r.congelation_id = c.id) END AS restante "
            + "FROM inventaire.congelation c LEFT JOIN inventaire.lot l ON l.locataire_id = c.locataire_id AND l.id = c.lot_id "
            + "WHERE c.locataire_id = :locataire";

    private static final String REGISTRE = INSCRIPTIONS + " AND c.site_id = :site) registre "
            + "WHERE (CAST(:seulementAuCongelateur AS boolean) = false OR restante > 0)";

    /**
     * Inscriptions encore au congélateur de plusieurs sites dont la date limite tombe au plus tard à l'horizon (VF-34b, ADR 0163) :
     * par site, les {@code :parSite} premières à échéance, en une requête.
     */
    public static final String CONGELATIONS_A_ECHEANCE_DES_SITES = "SELECT * FROM (SELECT registre.*, ROW_NUMBER() OVER (PARTITION BY "
            + "site_id ORDER BY utiliser_au_plus_tard, enregistre_le, id) AS rang" + INSCRIPTIONS + " AND c.site_id IN (:sites) "
            + "AND c.utiliser_au_plus_tard <= :horizon) registre WHERE restante > 0) classes WHERE rang <= :parSite "
            + "ORDER BY site_id, rang";

    public static final String CONGELATIONS = "SELECT *" + REGISTRE
            + " ORDER BY utiliser_au_plus_tard, enregistre_le, id LIMIT :taille OFFSET :decalage";

    public static final String COMPTE_CONGELATIONS = "SELECT COUNT(*)" + REGISTRE;

    private LotsSql() {
    }
}
