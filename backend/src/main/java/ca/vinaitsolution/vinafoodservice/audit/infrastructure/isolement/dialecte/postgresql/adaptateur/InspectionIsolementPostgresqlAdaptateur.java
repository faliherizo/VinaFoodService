package ca.vinaitsolution.vinafoodservice.audit.infrastructure.isolement.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TableIsolementVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;

/**
 * Isolement lu dans le catalogue PostgreSQL avec le rôle applicatif lui-même (MT-09 c, règle 2) : ce que la base applique réellement,
 * non ce que la documentation affirme. Propre à PostgreSQL (ADR 0189, lot 5) : {@code pg_class}, {@code pg_policy},
 * {@code pg_roles} ; chaque SGBD a son catalogue.
 */
@DialectePostgresql
public class InspectionIsolementPostgresqlAdaptateur implements InspectionIsolement {

    static final String TABLES = "SELECT n.nspname || '.' || c.relname AS nom, c.relrowsecurity AS active, c.relforcerowsecurity AS forcee, "
            + "EXISTS (SELECT 1 FROM pg_policy p WHERE p.polrelid = c.oid) AS politique, has_table_privilege(c.oid, 'DELETE') AS suppression "
            + "FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
            + "WHERE c.relkind = 'r' AND n.nspname NOT IN ('pg_catalog', 'information_schema', 'public') "
            + "AND EXISTS (SELECT 1 FROM pg_attribute a WHERE a.attrelid = c.oid AND a.attname = 'locataire_id' AND NOT a.attisdropped) "
            + "ORDER BY 1 LIMIT 500";
    static final String CONTOURNEMENT = "SELECT rolbypassrls OR rolsuper FROM pg_roles WHERE rolname = current_user";

    private final JdbcClient jdbc;

    public InspectionIsolementPostgresqlAdaptateur(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @ReferentielBorne
    public List<TableIsolementVue> tables() {
        return jdbc.sql(TABLES).query((ligne, rang) -> new TableIsolementVue(ligne.getString("nom"), ligne.getBoolean("active"),
                ligne.getBoolean("forcee"), ligne.getBoolean("politique"), ligne.getBoolean("suppression"))).list();
    }

    @Override
    public boolean roleContourneLaRls() {
        return jdbc.sql(CONTOURNEMENT).query(Boolean.class).single();
    }
}
