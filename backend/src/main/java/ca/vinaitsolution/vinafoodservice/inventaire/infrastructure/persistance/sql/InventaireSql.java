package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql;

/**
 * Requêtes natives paramétrées du module inventaire (aucune concaténation de valeur). Le journal n'a que des INSERT : aucune
 * requête ne modifie ni ne supprime un mouvement (ADR 0123).
 */
public final class InventaireSql {

    public static final String AJOUT_MOUVEMENT = "INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, "
            + "quantite, unite_id, cout_unitaire, valeur, motif_id, commentaire, origine_type, origine_id, auteur, survenu_le) VALUES "
            + "(:locataire, :id, :site, :denree, :nature, :quantite, :unite, :cout, :valeur, :motif, :commentaire, :origineType, "
            + ":origineId, :auteur, :survenuLe)";

    public static final String EXISTE_ORIGINE = "SELECT EXISTS (SELECT 1 FROM inventaire.mouvement WHERE locataire_id = :locataire "
            + "AND site_id = :site AND origine_type = :origineType AND origine_id = :origineId AND denree_id = :denree)";

    /** Un mouvement du site d'une autre origine, ou sans origine (saisie directe) : le site est en exploitation (VF-49). */
    public static final String MOUVEMENT_HORS_ORIGINE = "SELECT EXISTS (SELECT 1 FROM inventaire.mouvement WHERE locataire_id = :locataire "
            + "AND site_id = :site AND origine_type IS DISTINCT FROM :origineType)";

    /** Position : sommes du journal, et le coût du dernier mouvement entrant valorisé à son coût (entrée, transfert entrant). */
    private static final String POSITIONS = "SELECT denree_id, SUM(quantite) AS quantite, SUM(valeur) AS valeur, "
            + "(ARRAY_AGG(cout_unitaire ORDER BY survenu_le DESC, id DESC) FILTER (WHERE nature = 'ENTREE' "
            + "OR (nature = 'TRANSFERT' AND quantite > 0)))[1] AS dernier_cout FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire AND site_id = :site";

    public static final String POSITION = POSITIONS + " AND denree_id = :denree GROUP BY denree_id";

    public static final String POSITIONS_SITE = POSITIONS + " GROUP BY denree_id";

    public static final String POSITIONS_DENREES = POSITIONS + " AND denree_id IN (:denrees) GROUP BY denree_id";

    /** Positions de plusieurs sites en une requête (VF-34b, ADR 0163) : mêmes sommes que {@link #POSITIONS_SITE}, par site. */
    public static final String POSITIONS_DES_SITES = "SELECT site_id, denree_id, SUM(quantite) AS quantite, SUM(valeur) AS valeur, "
            + "(ARRAY_AGG(cout_unitaire ORDER BY survenu_le DESC, id DESC) FILTER (WHERE nature = 'ENTREE' "
            + "OR (nature = 'TRANSFERT' AND quantite > 0)))[1] AS dernier_cout FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) GROUP BY site_id, denree_id";

    public static final String STOCKS = "SELECT site_id, SUM(valeur) AS valeur, COUNT(*) FILTER (WHERE quantite <> 0) AS denrees "
            + "FROM (SELECT site_id, denree_id, SUM(quantite) AS quantite, SUM(valeur) AS valeur FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire GROUP BY site_id, denree_id) positions GROUP BY site_id";

    private static final String FILTRE_MOUVEMENTS = " FROM inventaire.mouvement WHERE locataire_id = :locataire AND site_id = :site "
            + "AND (CAST(:denree AS uuid) IS NULL OR denree_id = :denree) "
            + "AND (CAST(:du AS timestamptz) IS NULL OR survenu_le >= :du) AND (CAST(:au AS timestamptz) IS NULL OR survenu_le < :au)";

    public static final String MOUVEMENTS = "SELECT id, nature, denree_id, quantite, unite_id, cout_unitaire, valeur, motif_id, "
            + "commentaire, origine_type, origine_id, auteur, survenu_le" + FILTRE_MOUVEMENTS
            + " ORDER BY survenu_le DESC, id DESC LIMIT :taille OFFSET :decalage";

    public static final String COMPTE_MOUVEMENTS = "SELECT COUNT(*)" + FILTRE_MOUVEMENTS;

    public static final String BILAN = "SELECT denree_id, nature, SIGN(quantite)::int AS signe, SUM(quantite) AS quantite, "
            + "SUM(valeur) AS valeur" + FILTRE_MOUVEMENTS + " GROUP BY denree_id, nature, SIGN(quantite)";

    public static final String VALEUR_ECARTS = "SELECT SUM(valeur) FROM inventaire.mouvement WHERE locataire_id = :locataire "
            + "AND origine_type = 'PRISE' AND origine_id = :prise";

    public static final String AJOUT_PRISE = "INSERT INTO inventaire.prise (locataire_id, id, site_id, periodicite_id, etat, "
            + "commencee_par, commencee_le) VALUES (:locataire, :id, :site, :periodicite, 'EN_COURS', :par, :le)";

    public static final String AJOUT_LIGNE = "INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id) "
            + "VALUES (:locataire, :prise, :denree)";

    public static final String COMPTE_LIGNE = "INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id, quantite, "
            + "est_confirmee, comptee_par, comptee_le, theorique, ecart) VALUES (:locataire, :prise, :denree, :quantite, :confirmee, :par, "
            + ":le, :theorique, :ecart) ON CONFLICT (locataire_id, prise_id, denree_id) DO UPDATE SET quantite = EXCLUDED.quantite, "
            + "est_confirmee = EXCLUDED.est_confirmee, comptee_par = EXCLUDED.comptee_par, comptee_le = EXCLUDED.comptee_le, "
            + "theorique = EXCLUDED.theorique, ecart = EXCLUDED.ecart";

    /** Verrouille la prise à terminer : seule une prise en cours fige ses lignes (le déclencheur refuserait ensuite). */
    public static final String PRISE_EN_COURS_VERROUILLEE = "SELECT id FROM inventaire.prise WHERE locataire_id = :locataire "
            + "AND id = :id AND etat = 'EN_COURS' FOR UPDATE";

    public static final String TERMINER_PRISE = "UPDATE inventaire.prise SET etat = 'TERMINEE', terminee_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND etat = 'EN_COURS'";

    private static final String PRISE_LUE = "SELECT p.id, p.site_id, p.periodicite_id, p.etat, p.commencee_par, p.commencee_le, "
            + "p.terminee_le, COUNT(l.denree_id) FILTER (WHERE l.quantite IS NOT NULL) AS comptees, COUNT(l.denree_id) AS a_compter, "
            + "COUNT(l.denree_id) FILTER (WHERE l.quantite IS NOT NULL AND NOT l.est_confirmee) AS a_confirmer "
            + "FROM inventaire.prise p LEFT JOIN inventaire.ligne_comptage l ON l.locataire_id = p.locataire_id AND l.prise_id = p.id "
            + "WHERE p.locataire_id = :locataire";

    private static final String GROUPE_PRISE = " GROUP BY p.id, p.site_id, p.periodicite_id, p.etat, p.commencee_par, "
            + "p.commencee_le, p.terminee_le";

    public static final String PRISE = PRISE_LUE + " AND p.id = :id" + GROUPE_PRISE;

    public static final String PRISE_EN_COURS = PRISE_LUE + " AND p.site_id = :site AND p.etat = 'EN_COURS'" + GROUPE_PRISE;

    public static final String DERNIERE_PRISE_TERMINEE = PRISE_LUE + " AND p.site_id = :site AND p.etat = 'TERMINEE'" + GROUPE_PRISE
            + " ORDER BY p.terminee_le DESC, p.id DESC LIMIT 1";

    public static final String PRISES_SITE = PRISE_LUE + " AND p.site_id = :site" + GROUPE_PRISE
            + " ORDER BY p.commencee_le DESC, p.id DESC LIMIT :taille OFFSET :decalage";

    public static final String COMPTE_PRISES = "SELECT COUNT(*) FROM inventaire.prise WHERE locataire_id = :locataire AND site_id = :site";

    public static final String LIGNES = "SELECT denree_id, quantite, est_confirmee, comptee_par, comptee_le, theorique, ecart "
            + "FROM inventaire.ligne_comptage WHERE locataire_id = :locataire AND prise_id = :prise ORDER BY denree_id";

    public static final String DERNIERS_COMPTAGES = "SELECT DISTINCT ON (l.denree_id) l.denree_id, l.quantite, p.terminee_le, "
            + "l.theorique FROM inventaire.ligne_comptage l JOIN inventaire.prise p ON p.locataire_id = l.locataire_id "
            + "AND p.id = l.prise_id WHERE l.locataire_id = :locataire AND p.site_id = :site AND p.etat = 'TERMINEE' "
            + "AND l.quantite IS NOT NULL AND l.theorique IS NOT NULL ORDER BY l.denree_id, p.terminee_le DESC, p.id DESC";

    /** Derniers comptes de plusieurs sites en une requête (VF-34b, ADR 0163) : le plus récent par site et par denrée. */
    public static final String DERNIERS_COMPTAGES_DES_SITES = "SELECT DISTINCT ON (p.site_id, l.denree_id) p.site_id, l.denree_id, "
            + "l.quantite, p.terminee_le, l.theorique FROM inventaire.ligne_comptage l JOIN inventaire.prise p "
            + "ON p.locataire_id = l.locataire_id AND p.id = l.prise_id WHERE l.locataire_id = :locataire AND p.site_id IN (:sites) "
            + "AND p.etat = 'TERMINEE' AND l.quantite IS NOT NULL AND l.theorique IS NOT NULL "
            + "ORDER BY p.site_id, l.denree_id, p.terminee_le DESC, p.id DESC";

    public static final String INSERTION_PARAMETRES = "INSERT INTO inventaire.parametres (locataire_id, seuil_ecart, comptage_aveugle, "
            + "delai_echeance, version, modifie_par, modifie_le) VALUES (:locataire, :seuil, :aveugle, :delai, :version, :par, :le) "
            + "ON CONFLICT (locataire_id) DO NOTHING";

    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE inventaire.parametres SET seuil_ecart = :seuil, "
            + "comptage_aveugle = :aveugle, delai_echeance = :delai, version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    private InventaireSql() {
    }
}
