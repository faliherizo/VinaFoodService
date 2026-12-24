package ca.vinaitsolution.vinafoodservice.documentation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-54 : le socle vient d'un produit de santé (ADR 0100) ; ses messages ne doivent pas réapparaître dans VinaFoodService. Les termes
 * refusés et les exceptions motivées sont des données (documentation/termes-hors-domaine.properties), pas du code. VF-86 : ses
 * données d'essai non plus (essais du serveur, BDD, e2e, essais d'intrusion, plans de mesure), lues ligne à ligne ; un fichier admis
 * est nommé avec son motif.
 */
class MessagesSansVestigeSanteTest {

    private static final String GARDE = "/documentation/termes-hors-domaine.properties";
    private static final String PREFIXE_TERME = "terme.";
    private static final String PREFIXE_EXCEPTION = "exception.";
    private static final String PREFIXE_RACINE_ESSAI = "essai.racine.";
    private static final String PREFIXE_TERME_ESSAI = "essai.terme.";
    private static final String PREFIXE_EXCEPTION_ESSAI = "essai.exception.";
    /** Dossier courant des essais du serveur (backend) : les racines et les fichiers admis lui sont relatifs. */
    private static final Path DOSSIER_SERVEUR = Path.of("");
    private static final Path GARDE_DU_CLIENT = Path.of("..", "frontend", "src", "test", "termesHorsDomaine.json");
    /** Fichiers lus comme du texte ; un fichier sans extension (script) l'est aussi. Les images et archives ne sont pas lues. */
    private static final Set<String> EXTENSIONS_TEXTE = Set.of("java", "ts", "tsx", "js", "json", "md", "jmx", "csv", "sh", "properties",
            "yml", "yaml", "txt", "sql", "xml", "feature");

    @ParameterizedTest
    @ValueSource(strings = {"/messages.properties", "/messages_en.properties"})
    void doitRefuserToutTermeDuDomaineDeLaSante(String ressource) throws IOException {
        // Arrange
        Properties garde = charger(GARDE);

        // Act
        List<String> trouves = vestiges(charger(ressource), garde);

        // Assert
        assertThat(trouves).isEmpty();
    }

    @Test
    void doitSignalerUnTermeDansLaCleCommeDansLeTexte() throws IOException {
        // Arrange
        Properties garde = charger(GARDE);
        Properties messages = new Properties();
        messages.setProperty("patient.introuvable", "Introuvable");
        messages.setProperty("menu.cycle.introuvable", "Message HL7 illisible");
        messages.setProperty("recette.introuvable", "Recette introuvable");

        // Act
        List<String> trouves = vestiges(messages, garde);

        // Assert
        assertThat(trouves).containsExactly("menu.cycle.introuvable — hl7", "patient.introuvable — patient");
    }

    @Test
    void doitMotiverChaqueExceptionEtViserUneCleExistante() throws IOException {
        // Arrange
        Properties garde = charger(GARDE);
        Set<String> cles = charger("/messages.properties").stringPropertyNames();

        // Act
        List<String> orphelines = exceptions(garde, PREFIXE_EXCEPTION).entrySet().stream()
                .filter(exception -> !cles.contains(exception.getKey()) || exception.getValue().isBlank())
                .map(Map.Entry::getKey).toList();

        // Assert
        assertThat(orphelines).isEmpty();
    }

    @Test
    void doitRefuserToutVestigeDeSanteDansLesDonneesDEssai() throws IOException {
        // Arrange
        Properties garde = charger(GARDE);

        // Act
        List<String> trouves = vestigesDesEssais(garde, DOSSIER_SERVEUR);

        // Assert
        assertThat(trouves).isEmpty();
    }

    @Test
    void doitSignalerUnVestigeDEssaiLigneParLigneHorsDesFichiersAdmis(@TempDir Path dossier) throws IOException {
        // Arrange
        Properties garde = charger(GARDE);
        Path essais = Files.createDirectories(dossier.resolve("src/test"));
        Files.writeString(essais.resolve("CataloguesTest.java"), "catalogue(\"allergene\");\ncatalogue(\"Pathogene\", \"SIL-P\");\n");
        Files.writeString(essais.resolve("MotDePasseTest.java"), "String BON = \"Hopital-2026\";\nrecepteurs.patienter();\n"
                + "nettoyer(\"désinfection\", \"toxi-infection alimentaire\");\n");
        Files.writeString(essais.resolve("Admis.java"), "role(\"approbation-depistage\");\n");
        Files.write(essais.resolve("photo.jpg"), "SIL-P".getBytes(StandardCharsets.UTF_8));
        Properties limitee = termesSeulement(garde);
        limitee.setProperty(PREFIXE_RACINE_ESSAI + "1", "src/test");
        limitee.setProperty(PREFIXE_EXCEPTION_ESSAI + "src/test/Admis.java", "Échantillon admis");

        // Act
        List<String> trouves = vestigesDesEssais(limitee, dossier);

        // Assert
        assertThat(trouves).containsExactly("src/test/CataloguesTest.java:2 — pathog[eè]ne",
                "src/test/CataloguesTest.java:2 — \\bSIL-P\\b", "src/test/MotDePasseTest.java:1 — h[ôo]pital");
    }

    @Test
    void doitParcourirDesDossiersExistantsEtMotiverChaqueFichierAdmis() throws IOException {
        // Arrange
        Properties garde = charger(GARDE);
        Map<String, String> admis = exceptions(garde, PREFIXE_EXCEPTION_ESSAI);

        List<String> racines = racinesDesEssais(garde);

        // Act
        List<String> introuvables = introuvables(racines, admis.keySet());

        // Assert
        assertThat(racines).isNotEmpty();
        assertThat(admis).isNotEmpty().allSatisfy((chemin, motif) -> assertThat(motif).isNotBlank());
        assertThat(introuvables).as("chemins relatifs au dossier backend, depuis lequel Maven joue les essais").isEmpty();
    }

    @Test
    void doitRefuserDansLesEssaisLesMemesTermesQueLaGardeDuClient() throws IOException {
        // Arrange
        Properties garde = charger(GARDE);
        JsonNode client = JsonMapper.builder().build().readTree(Files.readString(GARDE_DU_CLIENT));

        // Act
        List<String> termesDuClient = client.get("termesEssais").valueStream().map(JsonNode::asString).toList();

        // Assert
        assertThat(enOrdre(garde, PREFIXE_TERME_ESSAI)).isEqualTo(termesDuClient);
    }

    private static List<String> vestiges(Properties messages, Properties garde) {
        List<Pattern> termes = garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(PREFIXE_TERME)).sorted()
                .map(nom -> Pattern.compile(garde.getProperty(nom), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)).toList();
        Set<String> admises = exceptions(garde, PREFIXE_EXCEPTION).keySet();
        return messages.stringPropertyNames().stream().filter(cle -> !admises.contains(cle)).sorted()
                .flatMap(cle -> termes.stream().filter(terme -> terme.matcher(cle).find()
                        || terme.matcher(messages.getProperty(cle)).find()).map(terme -> cle + " — " + terme.pattern()))
                .toList();
    }

    private static Map<String, String> exceptions(Properties garde, String prefixe) {
        return garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(prefixe))
                .collect(Collectors.toMap(nom -> nom.substring(prefixe.length()), garde::getProperty));
    }

    /** Lignes des fichiers d'essai qui portent un terme refusé, hors fichiers admis : « chemin:ligne — terme ». */
    private static List<String> vestigesDesEssais(Properties garde, Path base) {
        List<Pattern> termes = enOrdre(garde, PREFIXE_TERME_ESSAI).stream()
                .map(terme -> Pattern.compile(terme, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)).toList();
        Set<String> admis = exceptions(garde, PREFIXE_EXCEPTION_ESSAI).keySet();
        return racinesDesEssais(garde).stream().flatMap(racine -> fichiers(base.resolve(racine)).stream())
                .map(fichier -> base.relativize(fichier).normalize().toString().replace('\\', '/'))
                .filter(chemin -> !admis.contains(chemin)).sorted()
                .flatMap(chemin -> lignesPortantUnTerme(base.resolve(chemin), chemin, termes)).toList();
    }

    private static Stream<String> lignesPortantUnTerme(Path fichier, String chemin, List<Pattern> termes) {
        List<String> lignes = lire(fichier).lines().toList();
        return IntStream.range(0, lignes.size()).boxed().flatMap(rang -> termes.stream()
                .filter(terme -> terme.matcher(lignes.get(rang)).find())
                .map(terme -> chemin + ":" + (rang + 1) + " — " + terme.pattern()));
    }

    /** Copie de la garde réduite à ses termes d'essai (sans racine ni fichier admis). */
    private static Properties termesSeulement(Properties garde) {
        Properties termes = new Properties();
        garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(PREFIXE_TERME_ESSAI))
                .forEach(nom -> termes.setProperty(nom, garde.getProperty(nom)));
        return termes;
    }

    /** Racines et fichiers admis absents du dossier du serveur, triés. */
    private static List<String> introuvables(List<String> racines, Set<String> admis) {
        return Stream.concat(racines.stream(), admis.stream()).filter(chemin -> !Files.exists(DOSSIER_SERVEUR.resolve(chemin)))
                .sorted().toList();
    }

    private static boolean estDuTexte(Path fichier) {
        String nom = fichier.getFileName().toString();
        int point = nom.lastIndexOf('.');
        return point <= 0 || EXTENSIONS_TEXTE.contains(nom.substring(point + 1));
    }

    private static List<String> racinesDesEssais(Properties garde) {
        return enOrdre(garde, PREFIXE_RACINE_ESSAI);
    }

    /** Valeurs des propriétés {@code <prefixe><n>}, dans l'ordre de leur rang n. */
    private static List<String> enOrdre(Properties garde, String prefixe) {
        return garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(prefixe))
                .sorted(Comparator.comparingInt(nom -> Integer.parseInt(nom.substring(prefixe.length()))))
                .map(garde::getProperty).toList();
    }

    private static List<Path> fichiers(Path racine) {
        try (Stream<Path> parcours = Files.walk(racine)) {
            return parcours.filter(Files::isRegularFile).filter(MessagesSansVestigeSanteTest::estDuTexte).toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Octets décodés en UTF-8 : un octet invalide devient un caractère de remplacement, sans échec. */
    private static String lire(Path fichier) {
        try {
            return new String(Files.readAllBytes(fichier), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static Properties charger(String ressource) throws IOException {
        Properties proprietes = new Properties();
        try (InputStream flux = MessagesSansVestigeSanteTest.class.getResourceAsStream(ressource)) {
            proprietes.load(new InputStreamReader(flux, StandardCharsets.UTF_8));
        }
        return proprietes;
    }
}
