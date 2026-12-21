package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat publié de l'API confronté à l'API réelle (ENF-03) : ce que le contrat annonce est ce que l'API applique. */
public class EtapesContratApi {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String IDENTIFIANT = "0f3c2b1a-0000-4000-8000-0000000062ff";
    private final Monde monde;
    private final Api api;
    private final Map<String, Integer> statuts = new TreeMap<>();

    public EtapesContratApi(Monde monde, Api api) {
        this.monde = monde;
        this.api = api;
    }

    /** Un appel par opération du contrat, chaque paramètre de chemin rempli par un identifiant que le tenant ne connaît pas. */
    @Quand("chaque opération du contrat publié est demandée sans jeton")
    public void demanderChaqueOperation() {
        JsonNode chemins = JSON.readTree(api.lire("", "/v3/api-docs").corps()).get("paths");
        chemins.properties().forEach(chemin -> chemin.getValue().propertyNames().forEach(methode -> {
            Monde.Reponse reponse = api.executer("", new Api.Requete(methode.toUpperCase(java.util.Locale.ROOT),
                    chemin.getKey().replaceAll("\\{[^}]+}", IDENTIFIANT), "", Map.of()));
            statuts.put(methode.toUpperCase(java.util.Locale.ROOT) + " " + chemin.getKey(), reponse.statut());
        }));
    }

    @Alors("seules les opérations publiques du jeu {texte} répondent autrement que par un refus d'authentification")
    public void seulesLesPubliquesRepondent(String jeu) {
        List<String> publiques = JeuDeDonnees.charger(jeu).noeud("/operationsPubliques").propertyStream().map(Map.Entry::getKey).sorted().toList();
        assertThat(statuts).as("opérations du contrat").hasSizeGreaterThan(400);
        assertThat(statuts.entrySet().stream().filter(operation -> operation.getValue() != 401).map(Map.Entry::getKey).toList())
                .as("opérations servies sans jeton").containsExactlyElementsOf(publiques);
    }

    @Et("la présentation du contrat annonce chaque point du jeu {texte}")
    public void laPresentationAnnonce(String jeu) {
        String presentation = JSON.readTree(monde.derniere().corps()).at("/info/description").asString();
        List<String> annonces = JeuDeDonnees.charger(jeu).noeud("/annonces").valueStream().map(JsonNode::asString).toList();
        assertThat(annonces).isNotEmpty().allSatisfy(annonce -> assertThat(presentation).contains(annonce));
    }
}
