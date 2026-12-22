package ca.vinaitsolution.vinafoodservice;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cliquet de l'ADR 0189 : tout accès aux données passe par JPA et HQL ; le SQL d'un SGBD ne vit que dans les paquets de dialecte. Les
 * classes livrées avant cette règle sont nommées dans {@value #LISTE} ; la liste ne peut que raccourcir : une classe nouvelle échoue,
 * une classe migrée (ou renommée, ou supprimée) restée dans la liste échoue aussi.
 */
@ArchTag("architecture")
@AnalyzeClasses(packages = ArchitectureTest.RACINE, importOptions = ImportOption.DoNotIncludeTests.class)
class AccesAuxDonneesTest {

    static final String LISTE = "/architecture/acces-sgbd-a-migrer.txt";
    /** Nommés un à un : un paquet « dialecte » ouvert ailleurs ne suffit pas à échapper à la règle. */
    private static final Set<String> DIALECTES = Set.of(
            ArchitectureTest.RACINE + ".commun.infrastructure.locataire.dialecte.postgresql.adaptateur",
            ArchitectureTest.RACINE + ".commun.infrastructure.persistance.dialecte.postgresql.adaptateur",
            // Destruction d'un tenant : fonction de la base qui parcourt son catalogue (ADR 0017, lot 5 de l'ADR 0189).
            ArchitectureTest.RACINE + ".locataire.infrastructure.persistance.dialecte.postgresql.adaptateur",
            // Archivage, disposition et destruction : fonctions de la base qui suppriment avec les droits de leur propriétaire (ADR 0015,
            // ADR 0031) ; inspection du catalogue ; export qui parcourt le catalogue sous la RLS (ADR 0016). Lot 5 de l'ADR 0189 (VF-74).
            ArchitectureTest.RACINE + ".retention.infrastructure.persistance.dialecte.postgresql.adaptateur",
            ArchitectureTest.RACINE + ".audit.infrastructure.isolement.dialecte.postgresql.adaptateur",
            ArchitectureTest.RACINE + ".portabilite.infrastructure.archive.dialecte.postgresql.adaptateur",
            // Diffusion entre instances : LISTEN / NOTIFY sur une connexion dédiée, que HQL ne sait pas dire (ADR 0194, VF-77).
            ArchitectureTest.RACINE + ".commun.infrastructure.diffusion.dialecte.postgresql.adaptateur");
    /**
     * Le nom d'un type couvre ses types imbriqués ({@code JdbcClient$StatementSpec}). Le pilote de PostgreSQL, compilé pour l'écoute
     * {@code LISTEN} / {@code NOTIFY} (ADR 0194), n'est employé que dans les paquets de dialecte.
     */
    private static final List<String> ACCES_JDBC = List.of("org.springframework.jdbc.core.", "javax.sql.", "java.sql.Connection",
            "java.sql.Statement", "java.sql.PreparedStatement", "org.postgresql.");

    @ArchTest
    static void accesDirectAuSgbdReserveAuxDialectesEtALaListeAMigrer(JavaClasses classes) {
        // Arrange
        Set<String> aMigrer = new TreeSet<>(liste());

        // Act
        Set<String> directes = classes.stream().filter(AccesAuxDonneesTest::accedeDirectementAuSgbd)
                .map(classe -> classe.getName().replaceFirst("\\$.*", "")).collect(Collectors.toCollection(TreeSet::new));

        // Assert
        assertThat(directes).as("Accès direct au SGBD hors dialecte (ADR 0189). En trop : écrire en HQL. Manquante : classe migrée, "
                + "retirer sa ligne de src/test/resources%s", LISTE).isEqualTo(aMigrer);
    }

    private static boolean accedeDirectementAuSgbd(JavaClass classe) {
        return !DIALECTES.contains(classe.getPackageName()) && (utiliseJdbc(classe) || appelleUneRequeteNative(classe)
                || declareUneRequeteNative(classe));
    }

    private static boolean utiliseJdbc(JavaClass classe) {
        return classe.getDirectDependenciesFromSelf().stream().map(dependance -> dependance.getTargetClass().getName())
                .anyMatch(nom -> ACCES_JDBC.stream().anyMatch(nom::startsWith));
    }

    private static boolean appelleUneRequeteNative(JavaClass classe) {
        return classe.getMethodCallsFromSelf().stream().anyMatch(appel -> appel.getName().startsWith("createNative"));
    }

    private static boolean declareUneRequeteNative(JavaClass classe) {
        return classe.getMethods().stream().anyMatch(methode -> methode.isAnnotatedWith(NativeQuery.class)
                || methode.tryGetAnnotationOfType(Query.class).map(Query::nativeQuery).orElse(false));
    }

    private static List<String> liste() {
        try (InputStream contenu = AccesAuxDonneesTest.class.getResourceAsStream(LISTE)) {
            return new String(contenu.readAllBytes(), StandardCharsets.UTF_8).lines().filter(ligne -> !ligne.isBlank())
                    .filter(ligne -> !ligne.startsWith("#")).map(ligne -> ArchitectureTest.RACINE + "." + ligne.strip()).toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
