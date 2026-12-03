package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.sql;

/** Requêtes du catalogue de la base pour l'export de portabilité (ADR 0016). */
public final class CatalogueExportSql {

    /** Tables de base portant {@code locataire_id}, visibles du rôle applicatif, hors schémas système et registre des tenants. */
    public static final String TABLES_DU_TENANT = "SELECT c.table_schema || '.' || c.table_name AS nom FROM information_schema.columns c "
            + "JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name "
            + "WHERE c.column_name = 'locataire_id' AND t.table_type = 'BASE TABLE' "
            + "AND c.table_schema NOT IN ('public', 'locataire', 'pg_catalog', 'information_schema') ORDER BY 1";

    private CatalogueExportSql() {
    }
}
