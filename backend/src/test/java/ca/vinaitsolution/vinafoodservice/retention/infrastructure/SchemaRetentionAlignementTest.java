package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.FamilleConservation;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-78 (ADR 0105) : la base migrée par tous les changesets, y compris ceux du socle de santé qu'on ne modifie jamais, est alignée
 * sur les familles et les catégories du code. La contrainte des familles de l'archive, la liste de {@code retention.disposer} et
 * les branches de {@code retention.archiver} et {@code retention.purger} disent exactement ce que le code déclare ; aucune
 * fonction de la base ne cite une famille ou une table des modules de santé, et aucun schéma de santé n'existe.
 */
class SchemaRetentionAlignementTest extends IntegrationPostgres {

    private static final Pattern LITTERAL = Pattern.compile("'([A-Z_]+)'");
    private static final Pattern BRANCHE = Pattern.compile("p_categorie = '([A-Z_]+)'");
    private static final List<String> VESTIGES = List.of("CLINIQUE", "SURVEILLANCE", "INTERVENTIONS", "intervention.");
    private static final List<String> SCHEMAS_SANTE = List.of("patient", "parcours", "laboratoire", "pharmacie", "microbiologie",
            "consommation", "decision", "suivi", "intervention", "rapport");

    @Test
    void doitLimiterLesFamillesDeLArchiveAuxFamillesDuCode() {
        // Act
        String definition = proprietaire().sql("SELECT pg_get_constraintdef(c.oid) FROM pg_constraint c "
                + "JOIN pg_namespace n ON n.oid = c.connamespace WHERE n.nspname = 'archive' AND c.conname = 'document_famille_ck'")
                .query(String.class).single();

        // Assert
        assertThat(litteraux(LITTERAL, definition)).isEqualTo(noms(FamilleConservation.values()));
    }

    @Test
    void doitDisposerExactementDesCategoriesDuCode() {
        // Act
        Set<String> disposees = litteraux(LITTERAL, listeExclue(corps("disposer")));

        // Assert
        assertThat(disposees).isEqualTo(noms(CategorieRetention.values()));
    }

    @Test
    void doitArchiverChaqueCategorie() {
        // Act
        Set<String> archivees = litteraux(BRANCHE, corps("archiver"));

        // Assert
        assertThat(archivees).isEqualTo(noms(CategorieRetention.values()));
    }

    @Test
    void doitNePurgerQueLesCategoriesDesFamillesNonProtegees() {
        // Act
        Set<String> purgees = litteraux(BRANCHE, corps("purger"));

        // Assert
        assertThat(purgees).isEqualTo(categoriesNonProtegees());
    }

    @Test
    void doitNeCiterDansAucuneFonctionNiFamilleNiTableDesModulesDeSante() {
        // Act
        List<String> fonctions = sourcesDesFonctions();

        // Assert
        assertThat(fonctions).isNotEmpty().noneMatch(SchemaRetentionAlignementTest::citeUnVestigeDeSante);
    }

    @Test
    void doitNAvoirAucunSchemaDesModulesDeSante() {
        // Act
        List<String> schemas = proprietaire().sql("SELECT nspname FROM pg_namespace").query(String.class).list();

        // Assert
        assertThat(schemas).contains("retention", "archive").doesNotContainAnyElementsOf(SCHEMAS_SANTE);
    }

    /** Corps des fonctions SQL des schémas applicatifs (hors catalogue système et fonctions en C), préfixés de leur nom. */
    private static List<String> sourcesDesFonctions() {
        return proprietaire().sql("SELECT n.nspname || '.' || p.proname || ' : ' || p.prosrc FROM pg_proc p "
                + "JOIN pg_namespace n ON n.oid = p.pronamespace WHERE n.nspname NOT IN ('pg_catalog', 'information_schema') "
                + "AND n.nspname NOT LIKE 'pg_%' AND p.prolang <> (SELECT oid FROM pg_language WHERE lanname = 'c')")
                .query(String.class).list();
    }

    private static boolean citeUnVestigeDeSante(String source) {
        return VESTIGES.stream().anyMatch(source::contains);
    }

    /** Partie du corps qui suit {@code NOT IN} : la liste des catégories que {@code disposer} accepte. */
    private static String listeExclue(String corps) {
        return corps.substring(corps.indexOf("NOT IN"));
    }

    private static Set<String> categoriesNonProtegees() {
        return Arrays.stream(CategorieRetention.values()).filter(categorie -> !categorie.famille().estProtegee())
                .map(Enum::name).collect(Collectors.toSet());
    }

    private static String corps(String fonction) {
        return proprietaire().sql("SELECT p.prosrc FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace "
                + "WHERE n.nspname = 'retention' AND p.proname = :fonction").param("fonction", fonction).query(String.class).single();
    }

    private static Set<String> litteraux(Pattern motif, String texte) {
        Matcher trouve = motif.matcher(texte);
        Set<String> valeurs = new TreeSet<>();
        while (trouve.find()) {
            valeurs.add(trouve.group(1));
        }
        return valeurs;
    }

    private static Set<String> noms(Enum<?>[] valeurs) {
        return Arrays.stream(valeurs).map(Enum::name).collect(Collectors.toCollection(TreeSet::new));
    }
}
