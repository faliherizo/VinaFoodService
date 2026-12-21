package ca.vinaitsolution.vinafoodservice.bdd.socle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Artefacts versionnés du dépôt qu'un scénario lit comme preuve (VF-62) : documentation remise au client, déploiement déclaré et
 * chaîne d'intégration. Les essais s'exécutent depuis {@code backend/}.
 */
public final class Depot {

    private static final Path RACINE = Path.of("..");
    private static final Path DEPLOIEMENT = RACINE.resolve(Path.of("infra", "terraform"));
    private static final Pattern RESSOURCE = Pattern.compile("^resource \"([a-z0-9_]+)\" \"([a-z0-9_]+)\" \\{$");

    private Depot() {
    }

    /** Ressource déclarée : type, nom et corps (espaces réduits, pour comparer sans égard à l'alignement). */
    public record Ressource(String type, String nom, String corps) {

        public String designation() {
            return type + "." + nom;
        }
    }

    public static String lire(String chemin) {
        return lire(RACINE.resolve(chemin));
    }

    public static boolean contient(String chemin) {
        return Files.exists(RACINE.resolve(chemin));
    }

    /** Fichiers Markdown d'un répertoire, sans descendre dans les sous-répertoires. */
    public static List<String> pages(String repertoire) {
        return fichiers(RACINE.resolve(repertoire), 1, ".md").stream().map(Depot::lire).toList();
    }

    public static List<String> repertoires(String repertoire) {
        try (Stream<Path> enfants = Files.list(RACINE.resolve(repertoire))) {
            return enfants.filter(Files::isDirectory).map(enfant -> enfant.getFileName().toString()).sorted().toList();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Texte de chaque fichier de déploiement (racine de production et racine de bascule), hors essais. */
    public static List<String> deploiement() {
        return fichiers(DEPLOIEMENT, 4, ".tf").stream().map(Depot::lire).toList();
    }

    public static List<Ressource> ressources() {
        return deploiement().stream().flatMap(texte -> ressources(texte).stream()).toList();
    }

    /** Un bloc de premier niveau s'ouvre en colonne 0 et se ferme par une accolade en colonne 0 (forme garantie par terraform fmt). */
    private static List<Ressource> ressources(String texte) {
        List<Ressource> trouvees = new ArrayList<>();
        Matcher ouverte = null;
        StringBuilder corps = new StringBuilder();
        for (String ligne : texte.split("\\R")) {
            Matcher ouverture = RESSOURCE.matcher(ligne);
            if (ouverture.matches()) {
                ouverte = ouverture;
                corps.setLength(0);
            } else if (ouverte != null && ligne.equals("}")) {
                trouvees.add(new Ressource(ouverte.group(1), ouverte.group(2), corps.toString().replaceAll("\\s+", " ")));
                ouverte = null;
            } else {
                corps.append(ligne).append('\n');
            }
        }
        return trouvees;
    }

    private static List<Path> fichiers(Path repertoire, int profondeur, String extension) {
        try (Stream<Path> fichiers = Files.walk(repertoire, profondeur)) {
            return fichiers.filter(fichier -> fichier.toString().endsWith(extension) && !fichier.toString().contains(".terraform")).sorted().toList();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    private static String lire(Path fichier) {
        try {
            return Files.readString(fichier, StandardCharsets.UTF_8);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }
}
