package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql;

/**
 * Requêtes natives de la file de reprise des imputations (VF-41, ADR 0169). Paramètres nommés seulement : aucune concaténation de
 * saisie. Les valeurs facultatives passent par un {@code CAST} pour que leur type ne dépende pas d'un {@code null}.
 */
public final class ImputationsSql {

    static final String COLONNES = "id, genre, source, fait_id, commande_id, reference, date_effet, devise, etat, essais, "
            + "prochain_essai, dernier_code, consignee_le, reprise_le";

    /** Premier échec d'un fait, ou fait déjà consigné (reprise ou abandonné) remis en attente ; rend l'identifiant concerné. */
    public static final String CONSIGNATION = """
            INSERT INTO finance.imputation_en_echec (locataire_id, id, genre, source, fait_id, commande_id, reference, date_effet, devise,
                                                     etat, essais, prochain_essai, dernier_code, consignee_le)
            VALUES (:locataire, :id, :genre, :source, :fait, CAST(:commande AS uuid), CAST(:reference AS varchar),
                    CAST(:dateEffet AS date), CAST(:devise AS char(3)), :etat, :essais, CAST(:prochainEssai AS timestamptz), :code, :le)
            ON CONFLICT (locataire_id, source, fait_id) DO UPDATE
                SET etat = EXCLUDED.etat, essais = EXCLUDED.essais, prochain_essai = EXCLUDED.prochain_essai,
                    dernier_code = EXCLUDED.dernier_code, reprise_le = NULL
                WHERE finance.imputation_en_echec.etat <> 'EN_ATTENTE'
            RETURNING id
            """;

    public static final String INSERTION_LIGNE = """
            INSERT INTO finance.ligne_imputation_en_echec (locataire_id, imputation_id, rang, site_id, nature, montant)
            VALUES (:locataire, :imputation, :rang, :site, :nature, :montant)
            ON CONFLICT DO NOTHING
            """;

    public static final String PAR_IDENTIFIANT = "SELECT " + COLONNES
            + " FROM finance.imputation_en_echec WHERE locataire_id = :locataire AND id = :id";

    public static final String LIGNES = """
            SELECT imputation_id, site_id, nature, montant FROM finance.ligne_imputation_en_echec
            WHERE locataire_id = :locataire AND imputation_id IN (:imputations) ORDER BY imputation_id, rang
            """;

    /**
     * Réservation des essais dus : le prochain essai est repoussé de la durée du bail ; les lignes verrouillées sont sautées. La
     * sélection bornée est une CTE, évaluée une seule fois (une sous-requête {@code IN} peut être réévaluée et dépasser la limite).
     */
    public static final String RESERVATION = """
            WITH dues AS (
                SELECT id FROM finance.imputation_en_echec
                WHERE locataire_id = :locataire AND etat = 'EN_ATTENTE' AND prochain_essai <= :maintenant
                ORDER BY prochain_essai, id LIMIT :limite FOR UPDATE SKIP LOCKED)
            UPDATE finance.imputation_en_echec i SET prochain_essai = :bail FROM dues
            WHERE i.locataire_id = :locataire AND i.id = dues.id
            RETURNING i.id, i.genre, i.source, i.fait_id, i.commande_id, i.reference, i.date_effet, i.devise, i.etat, i.essais,
                      i.prochain_essai, i.dernier_code, i.consignee_le, i.reprise_le
            """;

    public static final String MISE_A_JOUR = """
            UPDATE finance.imputation_en_echec
            SET etat = :etat, essais = :essais, prochain_essai = CAST(:prochainEssai AS timestamptz), dernier_code = :code,
                reprise_le = CAST(:repriseLe AS timestamptz)
            WHERE locataire_id = :locataire AND id = :id
            """;

    public static final String NOMBRE = """
            SELECT count(*) FROM finance.imputation_en_echec
            WHERE locataire_id = :locataire AND (:tousEtats OR etat = :etat)
            """;

    public static final String LISTE = "SELECT " + COLONNES + """
             FROM finance.imputation_en_echec
            WHERE locataire_id = :locataire AND (:tousEtats OR etat = :etat)
            ORDER BY consignee_le DESC, id LIMIT :taille OFFSET :decalage
            """;

    private ImputationsSql() {
    }
}
