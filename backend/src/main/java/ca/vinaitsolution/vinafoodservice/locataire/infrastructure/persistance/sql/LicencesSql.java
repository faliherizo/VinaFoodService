package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql;

/** Requêtes des relevés des licences (ADR 0114) ; paramètres nommés, toujours filtrées par le tenant (RLS du tenant). */
public final class LicencesSql {

    /** Ajout seul et idempotent : un second relevé du même jour n'écrit rien (0 ligne) et laisse le premier intact. */
    public static final String AJOUT_RELEVE = "INSERT INTO locataire.releve_licences (locataire_id, jour, utilisateurs_actifs, "
            + "sites_actifs, releve_le) VALUES (:locataire, :jour, :utilisateurs, :sites, :le) "
            + "ON CONFLICT (locataire_id, jour) DO NOTHING";

    /** Bornes facultatives : une borne absente ne filtre rien ; l'ordre suit la clé primaire, à rebours. */
    private static final String FILTRE = " FROM locataire.releve_licences WHERE locataire_id = :locataire "
            + "AND (CAST(:du AS DATE) IS NULL OR jour >= CAST(:du AS DATE)) "
            + "AND (CAST(:au AS DATE) IS NULL OR jour <= CAST(:au AS DATE))";

    public static final String RELEVES = "SELECT jour, utilisateurs_actifs, sites_actifs, releve_le" + FILTRE
            + " ORDER BY jour DESC LIMIT :limite OFFSET :decalage";

    public static final String NOMBRE_RELEVES = "SELECT count(*)" + FILTRE;

    private LicencesSql() {
    }
}
