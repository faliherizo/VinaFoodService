package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ArchiveTenant;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.EntreeEmpreinte;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.sql.CatalogueExportSql;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.io.OutputStream;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipOutputStream;

/**
 * Archive ZIP du tenant (MT-09 a, ADR 0016) : catalogue lu sous la RLS, un CSV par table dans un instantané en lecture seule
 * (REPEATABLE READ), secrets d'authentification exclus, manifeste des empreintes en dernier.
 */
@Component
public class ArchiveTenantZipAdaptateur implements ArchiveTenant {

    /** Tables exclues du parcours générique, avec leur motif (règle 1). */
    public static final Map<String, String> EXCLUSIONS = Map.of(
            "identite.compte_local", "empreintes de mot de passe : secrets d'authentification, jamais exportés (ADR 0039)",
            "identite.lien_reinitialisation", "liens de réinitialisation en cours : secrets éphémères, jamais exportés (ADR 0039)");
    private static final Pattern NOM_SUR = Pattern.compile("[a-z_][a-z0-9_]*\\.[a-z_][a-z0-9_]*");
    private static final int LOT = 1000;
    private static final int LIGNES_PAR_LECTURE = 500;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate instantane;
    private final Dependances dependances;

    /** Portée du tenant, horloge et sérialisation du manifeste. */
    public record Dependances(PorteeLocataire portee, Horloge horloge, JsonMapper json) {
    }

    public ArchiveTenantZipAdaptateur(JdbcTemplate jdbc, PlatformTransactionManager transactions, Dependances dependances) {
        this.jdbc = new JdbcTemplate(jdbc.getDataSource());
        this.jdbc.setFetchSize(LIGNES_PAR_LECTURE);
        this.instantane = new TransactionTemplate(transactions);
        this.instantane.setReadOnly(true);
        this.instantane.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.dependances = dependances;
    }

    @Override
    public void ecrire(LocataireId locataire, OutputStream sortie) {
        ZipOutputStream zip = new ZipOutputStream(sortie);
        instantane.executeWithoutResult(etat -> {
            dependances.portee().appliquer(locataire);
            List<EntreeEmpreinte.Bilan> bilans = new ArrayList<>();
            tables().stream().filter(table -> !EXCLUSIONS.containsKey(table)).forEach(table -> bilans.add(table(zip, table)));
            EntreeEmpreinte.brut(zip, "manifeste.json", manifeste(locataire, bilans));
        });
        EntreeEmpreinte.terminer(zip);
    }

    /** Tables du tenant dans le catalogue, noms validés (aucune saisie n'entre dans le SQL). */
    public List<String> tables() {
        return jdbc.queryForList(CatalogueExportSql.TABLES_DU_TENANT, String.class).stream().filter(NOM_SUR.asMatchPredicate()).toList();
    }

    private EntreeEmpreinte.Bilan table(ZipOutputStream zip, String table) {
        EntreeEmpreinte entree = new EntreeEmpreinte(zip, table + ".csv");
        jdbc.query("SELECT * FROM " + table, (ResultSet ligne) -> ecrireLigne(entree, ligne));
        if (!entree.estEntame()) {
            entree.entete(colonnes(table));
        }
        return entree.fermer(table);
    }

    private static void ecrireLigne(EntreeEmpreinte entree, ResultSet ligne) throws SQLException {
        ResultSetMetaData meta = ligne.getMetaData();
        if (!entree.estEntame()) {
            List<String> colonnes = new ArrayList<>();
            for (int rang = 1; rang <= meta.getColumnCount(); rang++) {
                colonnes.add(meta.getColumnName(rang));
            }
            entree.entete(colonnes);
        }
        List<String> valeurs = new ArrayList<>();
        for (int rang = 1; rang <= meta.getColumnCount(); rang++) {
            valeurs.add(valeur(ligne, rang, meta.getColumnType(rang)));
        }
        entree.ligne(valeurs);
    }

    private static String valeur(ResultSet ligne, int rang, int type) throws SQLException {
        if (type == Types.BINARY || type == Types.VARBINARY || type == Types.LONGVARBINARY) {
            byte[] octets = ligne.getBytes(rang);
            return octets == null ? null : Base64.getEncoder().encodeToString(octets);
        }
        return ligne.getString(rang);
    }

    private List<String> colonnes(String table) {
        String[] parties = table.split("\\.");
        return jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_schema = ? AND table_name = ? "
                + "ORDER BY ordinal_position", String.class, parties[0], parties[1]);
    }

    /**
     * L'archive est fidèle (réimport, ADR 0016) : aucune valeur n'est neutralisée. Ouverte dans un tableur, une cellule commençant par
     * =, +, -, @, une tabulation ou un retour chariot peut être lue comme une formule (décision du 25 novembre 2026, écart E-11).
     */
    static final String AVERTISSEMENT = "Archive fidèle aux données : aucune valeur n'est neutralisée. Ne pas ouvrir les CSV directement "
            + "dans un tableur (une cellule commençant par =, +, -, @, une tabulation ou un retour chariot peut y devenir une formule) ; "
            + "les importer comme texte. / Faithful archive: no value is neutralized. Do not open the CSV files directly in a spreadsheet "
            + "(a cell starting with =, +, -, @, a tab or a carriage return may become a formula); import them as text.";

    private byte[] manifeste(LocataireId locataire, List<EntreeEmpreinte.Bilan> bilans) {
        Map<String, Object> manifeste = new LinkedHashMap<>();
        manifeste.put("format", 1);
        manifeste.put("tenant", locataire.valeur().toString());
        manifeste.put("genereLe", dependances.horloge().maintenant().toString());
        manifeste.put("encodage", "UTF-8, CSV RFC 4180, binaires en Base64");
        manifeste.put("avertissement", AVERTISSEMENT);
        manifeste.put("fichiers", bilans.stream().map(bilan -> Map.of("fichier", bilan.table() + ".csv", "table", bilan.table(),
                "lignes", bilan.lignes(), "sha256", bilan.sha256())).toList());
        return dependances.json().writeValueAsBytes(manifeste);
    }
}
