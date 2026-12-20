package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql;

/**
 * Requêtes natives des budgets et du journal financier (VF-22) : clauses fixes, paramètres toujours liés (jamais concaténés). Les
 * filtres facultatifs passent par un drapeau ({@code :tousSites}, {@code :toutesNatures}…) plutôt que par une clause ajoutée.
 */
public final class BudgetsSql {

    public static final String INSERTION_BUDGET = "INSERT INTO finance.budget (locataire_id, id, site_id, prestataire_id, prestataire_nom, "
            + "exercice, devise, revision_courante, version, modifie_par, modifie_le, periode_du, periode_au) VALUES (:locataire, :id, :site, "
            + ":prestataire, :nom, :exercice, :devise, :revision, :version, :par, :le, :du, :au) "
            + "ON CONFLICT (locataire_id, site_id, exercice, prestataire_id) DO NOTHING";

    public static final String INSERTION_REVISION = "INSERT INTO finance.revision_budget (locataire_id, budget_id, numero, montant_annuel, "
            + "saisie_par, saisie_le, approuvee_par, approuvee_le) VALUES (:locataire, :budget, :numero, :annuel, :par, :le, :approuveePar, "
            + ":approuveeLe)";

    public static final String INSERTION_MONTANT = "INSERT INTO finance.montant_budget (locataire_id, budget_id, revision, mois, montant) "
            + "VALUES (:locataire, :budget, :revision, :mois, :montant)";

    /** Suivi d'un budget sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_BUDGET = "UPDATE finance.budget SET revision_courante = :revision, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    public static final String APPROBATION_REVISION = "UPDATE finance.revision_budget SET approuvee_par = :par, approuvee_le = :le "
            + "WHERE locataire_id = :locataire AND budget_id = :budget AND numero = :numero AND approuvee_le IS NULL";

    public static final String NUMEROS_REVISIONS = "SELECT COALESCE(MAX(numero), 0) FROM finance.revision_budget "
            + "WHERE locataire_id = :locataire AND budget_id = :budget";

    public static final String BUDGET = "SELECT id, site_id, prestataire_id, prestataire_nom, exercice, devise, revision_courante, version, "
            + "modifie_par, modifie_le, periode_du, periode_au FROM finance.budget WHERE locataire_id = :locataire AND id = :id";

    public static final String REVISIONS = "SELECT r.numero, r.saisie_par, r.saisie_le, r.approuvee_par, r.approuvee_le, m.mois, m.montant "
            + "FROM finance.revision_budget r JOIN finance.montant_budget m ON m.locataire_id = r.locataire_id AND m.budget_id = r.budget_id "
            + "AND m.revision = r.numero WHERE r.locataire_id = :locataire AND r.budget_id = :budget ORDER BY r.numero, m.mois";

    private static final String FILTRE_BUDGETS = "FROM finance.budget b JOIN finance.revision_budget r ON r.locataire_id = b.locataire_id "
            + "AND r.budget_id = b.id AND r.numero = b.revision_courante WHERE b.locataire_id = :locataire "
            + "AND (:tousExercices OR b.exercice = :exercice) AND (:tousSites OR b.site_id IN (:sites)) "
            + "AND (:toutePortee OR b.site_id IN (:portee)) "
            + "AND (:tousEtats OR (r.approuvee_le IS NOT NULL) = :approuve)";

    public static final String NOMBRE_BUDGETS = "SELECT COUNT(*) " + FILTRE_BUDGETS;

    public static final String BUDGETS = "SELECT b.id, b.site_id, b.prestataire_id, b.prestataire_nom, b.exercice, b.devise, "
            + "b.revision_courante, b.version, r.approuvee_le IS NOT NULL, r.montant_annuel, "
            + "(SELECT MAX(a.numero) FROM finance.revision_budget a WHERE a.locataire_id = b.locataire_id AND a.budget_id = b.id "
            + "AND a.approuvee_le IS NOT NULL), b.periode_du, b.periode_au " + FILTRE_BUDGETS
            + " ORDER BY b.exercice DESC, b.site_id, b.periode_du LIMIT :taille OFFSET :decalage";

    /** Budgets d'un exercice et montants de leur dernière révision approuvée (aucune ligne de montant sans approbation). */
    public static final String BUDGETS_EXERCICE = "SELECT b.id, b.site_id, b.prestataire_id, b.prestataire_nom, "
            + "(SELECT r.approuvee_le IS NOT NULL FROM finance.revision_budget r WHERE r.locataire_id = b.locataire_id "
            + "AND r.budget_id = b.id AND r.numero = b.revision_courante), m.mois, m.montant, b.periode_du, b.periode_au "
            + "FROM finance.budget b LEFT JOIN LATERAL (SELECT MAX(a.numero) AS numero FROM finance.revision_budget a "
            + "WHERE a.locataire_id = b.locataire_id AND a.budget_id = b.id AND a.approuvee_le IS NOT NULL) ap ON TRUE "
            + "LEFT JOIN finance.montant_budget m ON m.locataire_id = b.locataire_id AND m.budget_id = b.id AND m.revision = ap.numero "
            + "WHERE b.locataire_id = :locataire AND b.exercice = :exercice ORDER BY b.site_id, b.periode_du, b.id, m.mois";

    public static final String PARAMETRES = "SELECT seuil_avertissement, seuil_critique, version, modifie_par, modifie_le "
            + "FROM finance.parametres_budget WHERE locataire_id = :locataire";

    public static final String INSERTION_PARAMETRES = "INSERT INTO finance.parametres_budget (locataire_id, seuil_avertissement, "
            + "seuil_critique, version, modifie_par, modifie_le) VALUES (:locataire, :avertissement, :critique, :version, :par, :le) "
            + "ON CONFLICT (locataire_id) DO NOTHING";

    public static final String MISE_A_JOUR_PARAMETRES = "UPDATE finance.parametres_budget SET seuil_avertissement = :avertissement, "
            + "seuil_critique = :critique, version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    public static final String INSERTION_ECRITURE = "INSERT INTO finance.ecriture (locataire_id, id, site_id, date_effet, nature, montant, "
            + "devise, source, fait_id, reference, commande_id, facture_id, inscrite_par, inscrite_le) VALUES (:locataire, :id, :site, "
            + ":date, :nature, :montant, :devise, :source, :fait, :reference, :commande, :facture, :par, :le) "
            + "ON CONFLICT (locataire_id, source, fait_id, nature, site_id) DO NOTHING";

    public static final String ECRITURE_INSCRITE = "SELECT EXISTS (SELECT 1 FROM finance.ecriture WHERE locataire_id = :locataire "
            + "AND source = :source AND fait_id = :fait AND nature = :nature AND site_id = :site)";

    /** Verrou consultatif de transaction : sérialise les imputations d'une même commande ou les débours d'une même facture. */
    public static final String VERROU = "SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))";

    public static final String INSCRIT_ACHAT = "SELECT COALESCE(SUM(montant) FILTER (WHERE nature = 'ENGAGEMENT'), 0), "
            + "COALESCE(SUM(montant) FILTER (WHERE nature = 'COMPTE_A_PAYER'), 0) FROM finance.ecriture "
            + "WHERE locataire_id = :locataire AND commande_id = :commande";

    /** Montant des factures d'une commande dans la devise de tenue : lignes converties une à une à la saisie (ADR 0172). */
    public static final String FACTURE_ACHAT = "SELECT SUM(l.montant_tenue) FROM finance.facture f "
            + "JOIN finance.ligne_facture l ON l.locataire_id = f.locataire_id AND l.facture_id = f.id "
            + "WHERE f.locataire_id = :locataire AND f.commande_id = :commande";

    public static final String SOLDE = "SELECT f.numero, f.site_id, f.devise_tenue, "
            + "(SELECT SUM(l.montant_tenue) FROM finance.ligne_facture l WHERE l.locataire_id = f.locataire_id "
            + "AND l.facture_id = f.id), "
            + "(SELECT COALESCE(SUM(e.montant), 0) FROM finance.ecriture e WHERE e.locataire_id = f.locataire_id AND e.facture_id = f.id "
            + "AND e.nature = 'DEBOURS') FROM finance.facture f WHERE f.locataire_id = :locataire AND f.id = :facture";

    public static final String CUMULS_PAR_SITE = "SELECT site_id, nature, SUM(montant) FROM finance.ecriture WHERE locataire_id = :locataire "
            + "AND date_effet BETWEEN :du AND :au AND site_id IN (:sites) GROUP BY site_id, nature";

    public static final String CUMULS_PAR_JOUR = "SELECT date_effet, nature, SUM(montant) FROM finance.ecriture "
            + "WHERE locataire_id = :locataire AND date_effet BETWEEN :du AND :au AND site_id IN (:sites) GROUP BY date_effet, nature";

    public static final String CUMULS_PAR_SITE_ET_JOUR = "SELECT site_id, date_effet, nature, SUM(montant) FROM finance.ecriture "
            + "WHERE locataire_id = :locataire AND date_effet BETWEEN :du AND :au AND site_id IN (:sites) "
            + "GROUP BY site_id, date_effet, nature ORDER BY site_id, date_effet";

    private static final String FILTRE_ECRITURES = "WHERE locataire_id = :locataire "
            + "AND date_effet BETWEEN :du AND :au AND (:tousSites OR site_id = :site) AND (:toutePortee OR site_id IN (:portee)) "
            + "AND (:toutesNatures OR nature = :nature)";

    public static final String NOMBRE_ECRITURES = "SELECT COUNT(*) FROM finance.ecriture " + FILTRE_ECRITURES;

    /** Montant d'origine d'une facture : somme de ses lignes dans sa devise, au cent. */
    private static final String MONTANT_ORIGINE = "(SELECT SUM(ROUND(l.quantite * l.prix, 2)) FROM finance.ligne_facture l "
            + "WHERE l.locataire_id = f.locataire_id AND l.facture_id = f.id)";

    /** Écritures, et la conversion de la facture étrangère qui les a fait naître (devise, montant d'origine, taux, date d'effet). */
    public static final String ECRITURES = "SELECT e.id, e.site_id, e.date_effet, e.nature, e.montant, e.devise, e.source, e.reference, "
            + "e.inscrite_le, c.devise_origine, c.montant_origine, c.taux_applique, c.taux_date FROM finance.ecriture e "
            + "LEFT JOIN LATERAL (SELECT f.devise AS devise_origine, " + MONTANT_ORIGINE + " AS montant_origine, f.taux AS taux_applique, "
            + "f.taux_date_effet AS taux_date FROM finance.facture f WHERE f.locataire_id = e.locataire_id AND f.id = e.facture_id "
            + "AND f.devise <> f.devise_tenue) c ON TRUE " + FILTRE_ECRITURES
            + " ORDER BY e.date_effet DESC, e.inscrite_le DESC, e.id LIMIT :taille OFFSET :decalage";

    private static final String FILTRE_COMPTES = "FROM finance.facture f WHERE f.locataire_id = :locataire "
            + "AND f.date_facture BETWEEN :du AND :au AND (:tousSites OR f.site_id = :site) AND (:toutePortee OR f.site_id IN (:portee))";

    public static final String NOMBRE_COMPTES = "SELECT COUNT(*) " + FILTRE_COMPTES;

    /** Comptes à payer dans la devise de tenue ; pour une facture étrangère, sa devise, son montant d'origine, le taux et sa date. */
    public static final String COMPTES = "SELECT f.id, f.numero, f.date_facture, f.fournisseur_nom, f.site_id, f.devise_tenue, "
            + "(SELECT SUM(l.montant_tenue) FROM finance.ligne_facture l WHERE l.locataire_id = f.locataire_id AND l.facture_id = f.id), "
            + "(SELECT COALESCE(SUM(e.montant), 0) FROM finance.ecriture e WHERE e.locataire_id = f.locataire_id AND e.facture_id = f.id "
            + "AND e.nature = 'DEBOURS'), f.devise, " + MONTANT_ORIGINE + ", f.taux, f.taux_date_effet " + FILTRE_COMPTES
            + " ORDER BY f.date_facture DESC, f.numero LIMIT :taille OFFSET :decalage";

    public static final String DERNIERE_ECRITURE = "SELECT MAX(date_effet) FROM finance.ecriture WHERE locataire_id = :locataire";

    public static final String INSERTION_PREVISIONNEL = "INSERT INTO finance.previsionnel_saisi (locataire_id, site_id, lundi, semaine, "
            + "montant, saisi_par, saisi_le) VALUES (:locataire, :site, :lundi, :semaine, :montant, :par, :le)";

    public static final String PREVISIONNELS = "SELECT DISTINCT ON (site_id, lundi) site_id, semaine, montant FROM finance.previsionnel_saisi "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND lundi BETWEEN :du AND :au ORDER BY site_id, lundi, saisi_le DESC";

    private BudgetsSql() {
    }
}
