package ca.vinaitsolution.vinafoodservice.documentation;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.swagger.v3.oas.annotations.media.Schema;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Normes §5 et §6.4 : le contrat versionné {@code docs/api/openapi.json} est celui du code (régénération explicite :
 * {@code -Dopenapi.regenerer=true}), chaque opération a sa ligne d'engagement dans {@code docs/performance/sli-slo-sla.md}, et aucun
 * nom de schéma n'est produit par deux DTO de formes différentes : springdoc les fondrait en un seul et retirerait du contrat les
 * champs de l'un d'eux. Deux DTO de même forme sous le même nom (identifiant créé) se confondent sans perte.
 */
class ContratApiDocumentationTest extends IntegrationPostgres {

    private static final Path CONTRAT = Path.of("..", "docs", "api", "openapi.json");
    private static final Path ENGAGEMENTS = Path.of("..", "docs", "performance", "sli-slo-sla.md");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String RACINE = "ca.vinaitsolution.vinafoodservice";
    private static final Pattern CITATION = Pattern.compile("`([^`]+)`");

    /** Deux réponses d'essai dont les types imbriqués portent le même nom simple : le cas que le contrat doit refuser. */
    private record ReponseA(List<Valeur> valeurs) {
        private record Valeur(String code) {
        }
    }

    private record ReponseB(List<Valeur> valeurs) {
        private record Valeur(long id) {
        }
    }

    /** Même nom simple et même forme que celui de ReponseA : un seul schéma, sans perte. */
    private record ReponseD(List<Valeur> valeurs) {
        private record Valeur(String code) {
        }
    }

    /** Même nom simple, mais un nom de schéma explicite : aucune collision. */
    private record ReponseC(List<Valeur> valeurs) {
        @Schema(name = "ValeurDeC")
        private record Valeur(long id) {
        }
    }

    @Test
    void doitVersionnerLeContratProduitParLeCode() throws Exception {
        // Arrange
        String produit = contratProduit();
        regenererSiDemande(produit);

        // Act
        JsonNode versionne = JSON.readTree(Files.readString(CONTRAT, StandardCharsets.UTF_8));

        // Assert
        assertThat(versionne).isEqualTo(JSON.readTree(produit));
    }

    @Test
    void doitEngagerChaqueOperationDansLeDocumentDesSlo() throws Exception {
        // Arrange
        String engagements = Files.readString(ENGAGEMENTS, StandardCharsets.UTF_8);

        // Act
        List<String> operations = operations(JSON.readTree(contratProduit()));

        // Assert
        assertThat(operations).isNotEmpty()
                .allSatisfy(operation -> assertThat(engagements).contains("`" + operation + "`"));
    }

    @Test
    void doitNEngagerAuSloQueDesOperationsDuContrat() throws Exception {
        // Arrange
        String engagements = Files.readString(ENGAGEMENTS, StandardCharsets.UTF_8);
        Set<String> operations = new TreeSet<>(operations(JSON.readTree(contratProduit())));

        // Act
        List<String> engagees = operationsEngagees(engagements);

        // Assert
        assertThat(engagees).isNotEmpty().allSatisfy(operation -> assertThat(operations).contains(operation));
    }

    @Test
    void doitLireLaPremiereCelluleDesLignesDuParagrapheDesEngagements() {
        // Arrange
        String document = String.join("\n", "## 2. Classes", "| `GET /api/v1/hors-paragraphe` | L1 |",
                "## 3. Engagements", "| Opération | Classe |", "|---|---|", "| `GET /api/v1/a` | L1 | note `x` |",
                "| `POST /api/v1/b` · `POST /api/v1/c` (plafond) | E1 |", "| Réception | E1 |", "## 4. Volume", "| `GET /api/v1/apres` | L1 |");

        // Act
        List<String> engagees = operationsEngagees(document);

        // Assert
        assertThat(engagees).containsExactly("GET /api/v1/a", "POST /api/v1/b", "POST /api/v1/c", "Réception");
    }

    @Test
    void doitDonnerAChaqueSchemaDuContratUnSeulDtoSource() throws Exception {
        // Arrange
        Set<String> schemas = schemas(JSON.readTree(contratProduit()));

        // Act
        Map<String, List<String>> collisions = collisions(dtoDuCode(), schemas);

        // Assert
        assertThat(schemas).isNotEmpty();
        assertThat(collisions).isEmpty();
    }

    @Test
    void doitDetecterDeuxDtoQuiProduisentLeMemeNomDeSchema() {
        // Act
        Map<String, List<String>> collisions = collisions(List.of(ReponseA.Valeur.class, ReponseB.Valeur.class,
                ReponseC.Valeur.class), Set.of("Valeur", "ValeurDeC"));

        // Assert
        assertThat(collisions).containsOnlyKeys("Valeur");
        assertThat(collisions.get("Valeur")).containsExactlyInAnyOrder(ReponseA.Valeur.class.getName(),
                ReponseB.Valeur.class.getName());
    }

    @Test
    void doitAdmettreDeuxDtoDeMemeFormeSousLeMemeNom() {
        // Act
        Map<String, List<String>> collisions = collisions(List.of(ReponseA.Valeur.class, ReponseD.Valeur.class),
                Set.of("Valeur"));

        // Assert
        assertThat(collisions).isEmpty();
    }

    /**
     * Noms de schéma (explicite par {@code @Schema(name)}, sinon nom simple) présents au contrat et produits par plusieurs DTO de
     * formes différentes, avec les DTO en cause.
     */
    static Map<String, List<String>> collisions(List<Class<?>> dto, Set<String> schemas) {
        return dto.stream().collect(Collectors.groupingBy(ContratApiDocumentationTest::nomDeSchema, TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream().filter(nom -> schemas.contains(nom.getKey())
                        && nom.getValue().stream().map(ContratApiDocumentationTest::forme).distinct().count() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, nom -> nom.getValue().stream().map(Class::getName).toList()));
    }

    /** Forme d'un DTO : ses composants (nom et type), ou son nom complet si ce n'est pas un record. */
    private static String forme(Class<?> dto) {
        return dto.isRecord() ? Arrays.stream(dto.getRecordComponents())
                .map(composant -> composant.getName() + ":" + composant.getGenericType().getTypeName())
                .collect(Collectors.joining(",")) : dto.getName();
    }

    private static String nomDeSchema(Class<?> dto) {
        Schema schema = dto.getAnnotation(Schema.class);
        return schema == null || schema.name().isEmpty() ? dto.getSimpleName() : schema.name();
    }

    /** Toutes les classes des paquets {@code api.dto}, types imbriqués compris. */
    private static List<Class<?>> dtoDuCode() {
        return new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(RACINE).stream()
                .filter(classe -> classe.getPackageName().contains(".api.dto")).map(JavaClass::reflect)
                .collect(Collectors.toList());
    }

    private static Set<String> schemas(JsonNode contrat) {
        Set<String> noms = new TreeSet<>();
        contrat.get("components").get("schemas").propertyNames().forEach(noms::add);
        return noms;
    }

    private String contratProduit() throws Exception {
        return mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static List<String> operations(JsonNode contrat) {
        List<String> operations = new ArrayList<>();
        contrat.get("paths").properties().forEach(chemin -> chemin.getValue().propertyNames()
                .forEach(methode -> operations.add(methode.toUpperCase() + " " + chemin.getKey())));
        return operations;
    }

    /**
     * Opérations citées dans la première cellule de chaque ligne de données du paragraphe 3 (« Engagements par opération ») : une
     * ligne qui n'engage pas une opération du contrat (opération retirée, traitement interne) y est refusée.
     */
    static List<String> operationsEngagees(String document) {
        int debut = document.indexOf("\n## 3.");
        int fin = document.indexOf("\n## 4.", debut + 1);
        return document.substring(debut, fin < 0 ? document.length() : fin).lines()
                .filter(ligne -> ligne.startsWith("| ") && !ligne.startsWith("| Opération"))
                .map(ligne -> ligne.substring(2, ligne.indexOf(" |", 1)))
                .flatMap(ContratApiDocumentationTest::operationsDeLaCellule)
                .toList();
    }

    /** Opérations citées entre accents graves dans une cellule ; à défaut, la cellule entière (qui n'engage alors rien). */
    private static Stream<String> operationsDeLaCellule(String cellule) {
        List<String> citees = CITATION.matcher(cellule).results().map(citation -> citation.group(1)).toList();
        return citees.isEmpty() ? Stream.of(cellule.strip()) : citees.stream();
    }

    private static void regenererSiDemande(String produit) throws IOException {
        if (Boolean.getBoolean("openapi.regenerer")) {
            Files.writeString(CONTRAT, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(JSON.readTree(produit))
                    + "\n", StandardCharsets.UTF_8);
        }
    }
}
