package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Depot;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Depot.Ressource;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exploitation déclarée (ENF-02, 13, 14, 17, 20, 25, 27, 28) : le déploiement et la chaîne d'intégration versionnés sont lus comme
 * des données. Ces scénarios prouvent ce qui est déclaré et appliqué par Terraform et la CI, pas une mesure en production.
 */
public class EtapesDeploiement {

    private static final String CATALOGUE = "docs/exploitation/catalogue-alertes.md";
    private static final Pattern REGION = Pattern.compile("\\b(?:us|eu|ap|ca|sa|me|af|il|mx|cn)-(?:gov-)?(?:north|south|east|west|central|northeast|"
            + "southeast|northwest|southwest)-\\d\\b");
    private static final Pattern NOM_ALARME = Pattern.compile("alarm_name = \"\\$\\{local\\.prefixe(?:_releve)?}-([^\"]+)\"");
    private static final Pattern GRAVITE = Pattern.compile("alarm_description = \"(S[1-4]) — ");
    private List<Ressource> ressources = List.of();
    private Map<String, Object> chaine = Map.of();

    @Quand("le déploiement déclaré est lu")
    public void lireLeDeploiement() {
        ressources = Depot.ressources();
        assertThat(ressources).hasSizeGreaterThan(100);
    }

    @Alors("il ne cite que les régions admises par le jeu {texte}")
    public void seulesLesRegionsAdmises(String jeu) {
        Set<String> citees = new TreeSet<>();
        Depot.deploiement().forEach(fichier -> REGION.matcher(fichier).results().forEach(region -> citees.add(region.group())));
        List<String> admises = JeuDeDonnees.charger(jeu).noeud("/regionsAdmises").valueStream().map(JsonNode::asString).toList();
        assertThat(citees).containsExactlyInAnyOrderElementsOf(admises);
    }

    /** Le jeu nomme, pour un engagement, les ressources qui le portent et les réglages exigés d'elles. */
    @Alors("il porte {texte} du jeu {texte}")
    public void ilPorte(String engagement, String jeu) {
        JsonNode exigees = JeuDeDonnees.charger(jeu).noeud("/engagements/" + engagement);
        assertThat(exigees.properties()).isNotEmpty();
        exigees.properties().forEach(exigee -> {
            List<Ressource> designees = ressources.stream().filter(ressource -> ressource.designation().equals(exigee.getKey())).toList();
            assertThat(designees).as("ressource %s", exigee.getKey()).isNotEmpty();
            designees.forEach(ressource -> exigee.getValue().forEach(reglage ->
                    assertThat(ressource.corps()).as(ressource.designation()).contains(reglage.asString())));
        });
    }

    @Alors("chaque alarme figure au catalogue des alertes avec la même gravité")
    public void chaqueAlarmeEstCataloguee() {
        List<Ressource> alarmes = ressources.stream().filter(ressource -> ressource.type().equals("aws_cloudwatch_metric_alarm")).toList();
        assertThat(alarmes).hasSizeGreaterThan(15).allSatisfy(alarme -> noms(alarme).forEach(nom -> {
            assertThat(ligneDuCatalogue("`…-" + nom + "`")).as(alarme.designation()).contains(premier(GRAVITE, alarme));
        }));
    }

    /** Une alarme déclinée par {@code each.key} porte un nom par clé de sa table {@code for_each}. */
    private static List<String> noms(Ressource alarme) {
        String nom = premier(NOM_ALARME, alarme);
        if (!nom.contains("${each.key}")) {
            return List.of(nom);
        }
        String table = premier(Pattern.compile("for_each = \\{ ([^}]+) }"), alarme);
        return Pattern.compile("(\\w+) = \"").matcher(table).results().map(cle -> nom.replace("${each.key}", cle.group(1))).toList();
    }

    private static String premier(Pattern motif, Ressource ressource) {
        Matcher trouve = motif.matcher(ressource.corps());
        assertThat(trouve.find()).as("%s de %s", motif, ressource.designation()).isTrue();
        return trouve.group(1);
    }

    private static String ligneDuCatalogue(String nom) {
        return Depot.lire(CATALOGUE).lines().filter(ligne -> ligne.startsWith("| ") && ligne.contains(nom)).findFirst()
                .orElseThrow(() -> new AssertionError(nom + " absent de " + CATALOGUE));
    }

    @Et("chaque règle de surveillance de l'API figure au guide avec la même gravité")
    public void chaqueRegleEstDecrite() {
        String guide = Depot.lire("docs/exploitation/surveillance-preventive.md");
        List<Map<String, Object>> regles = new ArrayList<>();
        liste(yaml("docs/exploitation/alertes-prometheus.yml").get("groups")).forEach(groupe -> regles.addAll(liste(groupe.get("rules"))));
        assertThat(regles).isNotEmpty().allSatisfy(regle -> assertThat(guide)
                .contains("| `" + regle.get("alert") + "` | " + table(regle.get("labels")).get("severity") + " |"));
    }

    @Alors("chaque ressource qui garde des données porte une clé de chiffrement")
    public void chaqueStockageEstChiffre() {
        List<Ressource> gardiennes = ressources.stream().filter(ressource -> Set.of("aws_db_instance", "aws_cloudwatch_log_group",
                "aws_secretsmanager_secret", "aws_sns_topic", "aws_backup_vault", "aws_s3_bucket_server_side_encryption_configuration")
                .contains(ressource.type())).toList();
        assertThat(gardiennes).hasSizeGreaterThan(15).allSatisfy(gardienne ->
                assertThat(gardienne.corps()).as(gardienne.designation()).containsPattern("kms_[a-z_]+ = |sse_algorithm = \"AES256\""));
        assertThat(noms("aws_s3_bucket_server_side_encryption_configuration")).containsExactlyInAnyOrderElementsOf(noms("aws_s3_bucket"));
    }

    private List<String> noms(String type) {
        return ressources.stream().filter(ressource -> ressource.type().equals(type)).map(Ressource::nom).toList();
    }

    @Quand("la chaîne d'intégration est lue")
    public void lireLaChaine() {
        chaine = table(yaml(".github/workflows/devsecops.yml").get("jobs"));
        assertThat(chaine).isNotEmpty();
    }

    @Alors("les images ne se construisent qu'après les contrôles du jeu {texte}")
    public void lesImagesAttendentLesControles(String jeu) {
        List<String> controles = JeuDeDonnees.charger(jeu).noeud("/controles").valueStream().map(JsonNode::asString).toList();
        assertThat(chaine).containsKeys(controles.toArray(String[]::new));
        assertThat(besoins("images")).containsExactlyInAnyOrderElementsOf(controles);
    }

    @Et("chaque image porte la révision qui l'a produite et son inventaire de composantes")
    public void chaqueImageEstTracee() {
        assertThat(table(table(chaine.get("images")).get("with")).get("etiquette")).isEqualTo("${{ github.sha }}");
        assertThat(Depot.lire(".github/workflows/_gabarit-images.yml")).contains("sbom: sbom-api.cdx.json", "sbom: sbom-web.cdx.json",
                "tags: vinafood/api:${{ inputs.etiquette }}", "tags: vinafood/web:${{ inputs.etiquette }}");
    }

    @Alors("le bilan attend chaque contrôle et échoue si un seul n'a pas réussi")
    public void leBilanEstBloquant() {
        List<String> autres = chaine.keySet().stream().filter(tache -> !tache.equals("bilan")).toList();
        String bilan = chaine.get("bilan").toString();
        assertThat(besoins("bilan")).containsExactlyInAnyOrderElementsOf(autres).contains("intrusion");
        assertThat(bilan).contains("= \"success\" ] || exit 1");
        String boucle = bilan.substring(bilan.indexOf("for r in"));
        assertThat(autres).allSatisfy(tache -> assertThat(boucle).contains("${{ needs." + tache + ".result }}"));
    }

    @SuppressWarnings("unchecked")
    private List<String> besoins(String tache) {
        return (List<String>) table(chaine.get(tache)).get("needs");
    }

    private static Map<String, Object> yaml(String chemin) {
        return new Yaml(new SafeConstructor(new LoaderOptions())).load(Depot.lire(chemin));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> table(Object noeud) {
        return (Map<String, Object>) noeud;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> liste(Object noeud) {
        return (List<Map<String, Object>>) noeud;
    }
}
