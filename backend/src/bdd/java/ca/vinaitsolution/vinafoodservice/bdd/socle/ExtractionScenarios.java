package ca.vinaitsolution.vinafoodservice.bdd.socle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Scénarios BDD écrits en Markdown (source unique, lisible par le client) : chaque fichier {@code src/bdd/scenarios/*.md} porte sa
 * fonctionnalité dans des blocs {@code ```gherkin} ; leur concaténation, dans l'ordre, devient le fichier {@code .feature} exécuté par
 * Cucumber. Le texte hors des blocs (contexte, exigences, données) reste de la documentation.
 */
public final class ExtractionScenarios {

    static final String OUVERTURE = "```gherkin";
    static final String FERMETURE = "```";

    private ExtractionScenarios() {
    }

    /** Gherkin des blocs {@code ```gherkin} d'un document Markdown, précédé d'un commentaire qui nomme sa source. */
    public static String gherkin(String markdown, String source) {
        List<String> lignes = new ArrayList<>();
        lignes.add("# Généré depuis " + source + " : ne pas modifier ce fichier.");
        boolean dansUnBloc = false;
        for (String ligne : markdown.split("\\R", -1)) {
            if (!dansUnBloc && ligne.strip().equals(OUVERTURE)) {
                dansUnBloc = true;
            } else if (dansUnBloc && ligne.strip().equals(FERMETURE)) {
                dansUnBloc = false;
                lignes.add("");
            } else if (dansUnBloc) {
                lignes.add(ligne);
            }
        }
        return String.join("\n", lignes);
    }

    /**
     * Extrait chaque {@code .md} du répertoire des scénarios en {@code .feature} dans le répertoire cible, recréé : il est vidé
     * d'abord, pour qu'une fonctionnalité dont le Markdown a été renommé, retiré ou vidé de ses blocs ne soit plus jouée.
     */
    public static List<Path> extraire(Path scenarios, Path cible) {
        try (Stream<Path> fichiers = Files.walk(scenarios)) {
            vider(cible);
            Files.createDirectories(cible);
            List<Path> produits = new ArrayList<>();
            for (Path markdown : fichiers.filter(chemin -> chemin.toString().endsWith(".md")).sorted().toList()) {
                String gherkin = gherkin(Files.readString(markdown, StandardCharsets.UTF_8), scenarios.relativize(markdown).toString());
                if (gherkin.contains("Fonctionnalité:")) {
                    Path feature = cible.resolve(markdown.getFileName().toString().replace(".md", ".feature"));
                    Files.writeString(feature, gherkin, StandardCharsets.UTF_8);
                    produits.add(feature);
                }
            }
            return produits;
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Supprime le répertoire cible et tout ce qu'il contient, s'il existe. */
    private static void vider(Path cible) throws IOException {
        if (!Files.exists(cible)) {
            return;
        }
        try (Stream<Path> contenu = Files.walk(cible)) {
            for (Path chemin : contenu.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(chemin);
            }
        }
    }
}
