package ca.vinaitsolution.vinafoodservice.bdd.socle;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Couverture des exigences du client par les scénarios (VF-62) : une exigence est couverte si le titre d'un scénario la nomme, ou si
 * la liste {@code exigences.json} dit pourquoi aucun scénario ne peut la prouver et où se trouve sa preuve. La liste ne porte que les
 * identifiants : le texte du client reste hors du dépôt, qui est public.
 */
public record CouvertureExigences(Set<String> identifiants, List<Dispense> dispenses, List<Scenario> scenarios) {

    private static final Pattern IDENTIFIANT = Pattern.compile("\\bE(?:NF|F)-\\d{2}\\b");
    private static final Pattern TITRE = Pattern.compile("^\\s*(?:Plan du )?Scénario\\s*:\\s*(.+)$");
    private static final Pattern REFUS = Pattern.compile("a le statut [45]\\d\\d|est refusée avec le code|« ?refusée ?»|accès lui est refusé");
    private static final Pattern SUCCES = Pattern.compile("a le statut [23]\\d\\d");
    private static final int MOTIF_MINIMAL = 80;

    /** Exigence qu'aucun scénario ne prouve, en tout ou en partie, avec son motif et ses preuves (chemins du dépôt). */
    public record Dispense(String id, boolean partielle, String motif, List<String> preuves) {
    }

    /** Scénario d'une fonctionnalité : son titre et ses étapes. */
    public record Scenario(String source, String titre, String etapes) {

        Set<String> exigences() {
            return IDENTIFIANT.matcher(titre).results().map(resultat -> resultat.group()).collect(Collectors.toCollection(TreeSet::new));
        }

        /** Un scénario qui ne montre qu'un refus prouve un contrôle d'accès ou une validation, pas la fonction demandée. */
        boolean montreLaFonction() {
            return SUCCES.matcher(etapes).find() || !REFUS.matcher(etapes).find();
        }
    }

    public static CouvertureExigences lire(Path liste, Path scenarios) {
        JsonNode racine = JsonMapper.builder().build().readTree(texte(liste));
        Set<String> identifiants = racine.get("identifiants").valueStream().map(JsonNode::asString)
                .collect(Collectors.toCollection(TreeSet::new));
        List<Dispense> dispenses = racine.get("horsExecution").valueStream().map(entree -> new Dispense(entree.get("id").asString(),
                entree.get("partielle").asBoolean(), entree.get("motif").asString(),
                entree.get("preuves").valueStream().map(JsonNode::asString).toList())).toList();
        return new CouvertureExigences(identifiants, dispenses, scenarios(scenarios));
    }

    /** Scénarios d'un document Markdown : les étapes vont d'un titre au suivant. */
    static List<Scenario> scenarios(String markdown, String source) {
        List<Scenario> trouves = new ArrayList<>();
        String titre = null;
        StringBuilder etapes = new StringBuilder();
        for (String ligne : ExtractionScenarios.gherkin(markdown, source).split("\\R")) {
            Matcher nouveau = TITRE.matcher(ligne);
            if (!nouveau.matches()) {
                etapes.append(ligne).append('\n');
                continue;
            }
            Optional.ofNullable(titre).ifPresent(precedent -> trouves.add(new Scenario(source, precedent, etapes.toString())));
            titre = nouveau.group(1);
            etapes.setLength(0);
        }
        Optional.ofNullable(titre).ifPresent(dernier -> trouves.add(new Scenario(source, dernier, etapes.toString())));
        return trouves;
    }

    /** Exigences sans scénario ni entrée dans la liste. */
    public List<String> sansPreuve() {
        return identifiants.stream().filter(id -> !nommees().contains(id) && dispense(id).isEmpty()).toList();
    }

    /** Identifiants nommés par un scénario ou par la liste, mais que le client n'a pas numérotés (faute de frappe). */
    public List<String> inconnues() {
        return Stream.concat(nommees().stream(), dispenses.stream().map(Dispense::id)).filter(id -> !identifiants.contains(id))
                .distinct().toList();
    }

    /** Entrées de la liste que les scénarios contredisent : dispense entière alors qu'un scénario existe, ou l'inverse. */
    public List<String> dispensesContredites() {
        return dispenses.stream().filter(dispense -> dispense.partielle() != nommees().contains(dispense.id())).map(Dispense::id).toList();
    }

    /** Entrées sans motif substantiel, sans preuve, ou dont une preuve n'existe pas dans le dépôt. */
    public List<String> dispensesMalJustifiees(Path depot) {
        return dispenses.stream().filter(dispense -> dispense.motif().strip().length() < MOTIF_MINIMAL || dispense.preuves().isEmpty()
                || dispense.preuves().stream().anyMatch(preuve -> !Files.exists(depot.resolve(preuve)))).map(Dispense::id).toList();
    }

    /** Exigences dont tous les scénarios ne montrent qu'un refus : l'exigence est nommée sans être exercée. */
    public List<String> jamaisExercees() {
        Set<String> exercees = scenarios.stream().filter(Scenario::montreLaFonction).flatMap(scenario -> scenario.exigences().stream())
                .collect(Collectors.toSet());
        return nommees().stream().filter(id -> !exercees.contains(id)).toList();
    }

    private Set<String> nommees() {
        return scenarios.stream().flatMap(scenario -> scenario.exigences().stream()).collect(Collectors.toCollection(TreeSet::new));
    }

    private Optional<Dispense> dispense(String id) {
        return dispenses.stream().filter(dispense -> dispense.id().equals(id)).findFirst();
    }

    private static List<Scenario> scenarios(Path repertoire) {
        try (Stream<Path> fichiers = Files.list(repertoire)) {
            return fichiers.filter(fichier -> fichier.toString().endsWith(".md")).sorted()
                    .flatMap(fichier -> scenarios(texte(fichier), fichier.getFileName().toString()).stream()).toList();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    private static String texte(Path fichier) {
        try {
            return Files.readString(fichier, StandardCharsets.UTF_8);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }
}
