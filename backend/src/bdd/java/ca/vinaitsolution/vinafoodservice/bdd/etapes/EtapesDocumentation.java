package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Depot;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Documentation remise au client confrontée à ce qu'elle décrit (ENF-01, ENF-06, ENF-07, ENF-22) : la base réelle, les dépendances
 * livrées, le déploiement déclaré. Un document périmé fait échouer le scénario.
 */
public class EtapesDocumentation {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String COMPOSANTES = "docs/architecture/composantes-tierces.md";
    private static final String DICTIONNAIRE = "docs/dictionnaire-donnees";
    private static final String DOCUMENTATION = "docs/README.md";
    private static final Pattern TABLE = Pattern.compile("^### `([a-z_]+\\.[a-z_0-9]+)`$");
    private static final Pattern COLONNE = Pattern.compile("^\\| `([a-z_0-9]+)` \\| [^|]+ \\| (?:oui|non) \\|.*");
    private static final Pattern DEPENDANCE = Pattern.compile("<dependency>(.*?)</dependency>", Pattern.DOTALL);
    private static final Pattern LIEN = Pattern.compile("\\]\\(([^)#]+)(?:#[^)]*)?\\)");
    private final Set<String> constates = new TreeSet<>();

    @Quand("les tables et les colonnes de la base sont relevées")
    public void releverLaBase() {
        constates.addAll(ContexteBdd.base().sql("""
                SELECT c.table_schema || '.' || c.table_name || '.' || c.column_name FROM information_schema.columns c
                JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name
                WHERE t.table_type = 'BASE TABLE' AND c.table_schema NOT IN ('pg_catalog', 'information_schema', 'public')
                AND NOT EXISTS (SELECT 1 FROM pg_inherits i JOIN pg_class p ON p.oid = i.inhrelid JOIN pg_namespace n ON n.oid = p.relnamespace
                WHERE n.nspname = t.table_schema AND p.relname = t.table_name)""").query(String.class).list());
    }

    @Alors("le dictionnaire de données décrit exactement ces tables et ces colonnes")
    public void leDictionnaireDecritLaBase() {
        Set<String> decrites = new TreeSet<>();
        Depot.pages(DICTIONNAIRE).forEach(page -> decrites.addAll(colonnes(page)));
        assertThat(constates).hasSizeGreaterThan(1000);
        assertThat(decrites).as("colonnes du dictionnaire").containsExactlyInAnyOrderElementsOf(constates);
    }

    @Et("chaque opération du contrat d'API figure au dictionnaire")
    public void chaqueOperationFigure() {
        String dictionnaire = String.join("\n", Depot.pages(DICTIONNAIRE));
        List<String> operations = new ArrayList<>();
        JSON.readTree(Depot.lire("docs/api/openapi.json")).get("paths").properties().forEach(chemin -> chemin.getValue().propertyNames()
                .forEach(methode -> operations.add("| " + methode.toUpperCase(java.util.Locale.ROOT) + " | `" + chemin.getKey() + "` |")));
        assertThat(operations).isNotEmpty().allSatisfy(operation -> assertThat(dictionnaire).contains(operation));
    }

    private static Set<String> colonnes(String page) {
        Set<String> trouvees = new TreeSet<>();
        String table = "";
        for (String ligne : page.split("\\R")) {
            Matcher titre = TABLE.matcher(ligne);
            Matcher colonne = COLONNE.matcher(ligne);
            if (titre.matches()) {
                table = titre.group(1);
            } else if (colonne.matches()) {
                trouvees.add(table + "." + colonne.group(1));
            }
        }
        return trouvees;
    }

    @Quand("les dépendances livrées du serveur et du client web sont relevées")
    public void releverLesDependances() {
        String pom = Depot.lire("backend/pom.xml");
        String declarees = pom.substring(pom.indexOf("</dependencyManagement>"), pom.indexOf("<build>"));
        DEPENDANCE.matcher(declarees).results().map(resultat -> resultat.group(1).replaceAll("(?s)<exclusions>.*?</exclusions>", ""))
                .filter(dependance -> !dependance.contains("<scope>test</scope>"))
                .forEach(dependance -> constates.add(balise(dependance, "groupId") + ":" + balise(dependance, "artifactId")));
        assertThat(constates).hasSizeGreaterThan(15);
    }

    @Alors("chacune figure à l'inventaire des composantes tierces avec sa version et sa licence")
    public void chacuneFigureALInventaire() {
        String inventaire = Depot.lire(COMPOSANTES);
        assertThat(constates).allSatisfy(dependance -> assertThat(inventaire)
                .containsPattern("\\| `" + Pattern.quote(dependance) + "` \\| [\\w.\\-]+ \\| [^|]{3,} \\|"));
        JSON.readTree(Depot.lire("frontend/package.json")).get("dependencies").properties().forEach(dependance ->
                assertThat(inventaire).as("version de %s", dependance.getKey()).contains(dependance.getValue().asString()));
    }

    @Quand("les services de l'hébergeur utilisés par le déploiement sont relevés")
    public void releverLesServices() {
        Depot.ressources().stream().map(Depot.Ressource::type).filter(type -> type.startsWith("aws_")).forEach(constates::add);
        assertThat(constates).hasSizeGreaterThan(30);
    }

    /** Le jeu relie chaque famille de ressources au service décrit ; une famille que le jeu ignore fait échouer le scénario. */
    @Alors("chacun est décrit parmi les composants de l'architecture, selon le jeu {texte}")
    public void chacunEstDecrit(String jeu) {
        Map<String, String> services = JeuDeDonnees.charger(jeu).noeud("/services").propertyStream()
                .collect(Collectors.toMap(Map.Entry::getKey, service -> service.getValue().asString()));
        String architecture = Depot.lire(COMPOSANTES);
        assertThat(constates).allSatisfy(type -> assertThat(services.entrySet()).as(type).anySatisfy(service -> {
            assertThat(type).startsWith(service.getKey());
            assertThat(architecture).contains(service.getValue());
        }));
    }

    /** Un module est un répertoire de premier niveau du produit ; {@code commun} porte les objets partagés, sans table ni route. */
    @Et("chaque module du produit a sa page au dictionnaire")
    public void chaqueModuleASaPage() {
        List<String> modules = Depot.repertoires("backend/src/main/java/ca/vinaitsolution/vinafoodservice").stream()
                .filter(module -> !module.equals("commun")).toList();
        assertThat(modules).hasSizeGreaterThan(20).allSatisfy(module ->
                assertThat(Depot.contient(DICTIONNAIRE + "/" + module + ".md")).as(module).isTrue());
    }

    @Quand("l'index de la documentation est lu")
    public void lireLIndex() {
        constates.addAll(LIEN.matcher(Depot.lire(DOCUMENTATION)).results().map((MatchResult lien) -> lien.group(1))
                .filter(lien -> !lien.startsWith("http")).toList());
        assertThat(constates).hasSizeGreaterThan(30);
    }

    @Alors("chaque document annoncé existe")
    public void chaqueDocumentExiste() {
        assertThat(constates).allSatisfy(lien -> assertThat(Depot.contient(Path.of("docs").resolve(lien).normalize().toString())).as(lien).isTrue());
    }

    @Et("l'index couvre chaque sujet du jeu {texte}")
    public void lIndexCouvre(String jeu) {
        List<String> sujets = JeuDeDonnees.charger(jeu).noeud("/sujetsDocumentes").valueStream().map(JsonNode::asString).toList();
        assertThat(constates).containsAll(sujets);
    }

    @Alors("l'aide de chaque écran, en français et en anglais, a un objet et des étapes")
    public void lAideEstComplete() {
        JsonNode francais = aide("fr-CA");
        JsonNode anglais = aide("en-CA");
        assertThat(francais.propertyNames()).hasSizeGreaterThan(50).containsExactlyElementsOf(anglais.propertyNames());
        assertThat(ecrans(francais)).allSatisfy(EtapesDocumentation::estComplete);
        assertThat(ecrans(anglais)).allSatisfy(EtapesDocumentation::estComplete);
    }

    private static void estComplete(Map.Entry<String, JsonNode> ecran) {
        assertThat(ecran.getValue().path("titre").asString("")).as(ecran.getKey()).isNotBlank();
        assertThat(ecran.getValue().path("objet").asString("")).as(ecran.getKey()).isNotBlank();
        assertThat(ecran.getValue().path("etapes").size()).as("étapes de %s", ecran.getKey()).isPositive();
    }

    private static List<Map.Entry<String, JsonNode>> ecrans(JsonNode aide) {
        return aide.propertyStream().filter(entree -> !entree.getKey().equals("ui")).toList();
    }

    private static JsonNode aide(String langue) {
        return JSON.readTree(Depot.lire("frontend/src/commun/i18n/ressources/" + langue + ".json")).get("aide");
    }

    private static String balise(String xml, String nom) {
        return xml.substring(xml.indexOf("<" + nom + ">") + nom.length() + 2, xml.indexOf("</" + nom + ">"));
    }
}
