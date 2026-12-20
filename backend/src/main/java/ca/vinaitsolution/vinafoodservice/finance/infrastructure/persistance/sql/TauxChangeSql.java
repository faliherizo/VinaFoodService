package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql;

/**
 * Requêtes natives du référentiel des taux de change (VF-44 ; ADR 0172) : clauses fixes, paramètres toujours liés, filtre facultatif
 * par drapeau ({@code :toutesDevises}).
 */
public final class TauxChangeSql {

    public static final String INSERTION = "INSERT INTO finance.taux_change (locataire_id, id, devise, date_effet, taux, source, saisi_par, "
            + "saisi_le) VALUES (:locataire, :id, :devise, :date, :taux, :source, :par, :le)";

    private static final String COLONNES = "SELECT id, devise, date_effet, taux, source, saisi_par, saisi_le FROM finance.taux_change ";

    /** Taux de la date d'effet la plus récente qui ne dépasse pas le jour, pour une devise. */
    public static final String CANDIDATS = COLONNES + "WHERE locataire_id = :locataire AND devise = :devise AND date_effet = "
            + "(SELECT MAX(date_effet) FROM finance.taux_change WHERE locataire_id = :locataire AND devise = :devise AND date_effet <= :jour)";

    private static final String FILTRE = "WHERE locataire_id = :locataire AND (:toutesDevises OR devise = :devise) ";

    public static final String NOMBRE = "SELECT COUNT(*) FROM finance.taux_change " + FILTRE;

    public static final String PAGE = COLONNES + FILTRE + "ORDER BY date_effet DESC, saisi_le DESC, id LIMIT :taille OFFSET :decalage";

    private TauxChangeSql() {
    }
}
