package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Profils;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.ParameterType;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Étapes communes à toutes les fonctionnalités : tenant du scénario, tenant de référence, appels génériques et vérification des
 * réponses. Les identifiants créés sont retenus sous un nom lisible (« installation CAMP-NORD », « lieu CAMP-NORD FROID »…).
 */
public class EtapesCommunes {

    private static final JeuDeDonnees REFERENCE = JeuDeDonnees.charger("tenant-reference");
    private final Monde monde;
    private final Api api;
    private final Profils profils;

    public EtapesCommunes(Monde monde, Api api, Profils profils) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
    }

    /** Texte entre guillemets français : « valeur ». */
    @ParameterType("«\\s?([^»]*?)\\s?»")
    public String texte(String valeur) {
        return valeur;
    }

    @Étantdonné("un tenant inscrit")
    public void unTenantInscrit() {
        Jetons.inscrire(monde.locataire());
    }

    @Étantdonné("le tenant de référence configuré par la pilote")
    public void leTenantDeReference() {
        String pilote = profils.jeton("pilote");
        for (JsonNode region : REFERENCE.noeud("/regions")) {
            monde.retenir("région " + region.get("code").asString(), creer(pilote, "/api/v1/regions", region.toString()));
        }
        for (JsonNode installation : REFERENCE.noeud("/installations")) {
            String code = installation.get("code").asString();
            String id = creer(pilote, "/api/v1/installations", site(installation));
            monde.retenir("installation " + code, id);
            for (JsonNode lieu : installation.get("lieuxStockage")) {
                monde.retenir("lieu " + code + " " + lieu.get("code").asString(),
                        creer(pilote, "/api/v1/installations/" + id + "/lieux-stockage", lieu.toString()));
            }
        }
    }

    /** Corps de création d'un site : la région est désignée par son code, résolue en identifiant retenu. */
    private String site(JsonNode installation) {
        String region = installation.has("region") ? ", \"regionId\": \"" + monde.identifiant("région " + installation.get("region").asString()) + "\"" : "";
        String capacite = installation.has("capacite") ? ", \"capacite\": " + installation.get("capacite").asInt() : "";
        return "{\"code\": \"" + installation.get("code").asString() + "\", \"nom\": \"" + installation.get("nom").asString()
                + "\", \"activeDu\": \"" + installation.get("activeDu").asString() + "\", \"fuseau\": \""
                + installation.get("fuseau").asString() + "\"" + region + capacite + "}";
    }

    /** Création attendue (201) : rend l'identifiant créé. */
    public String creer(String jeton, String chemin, String corps) {
        Monde.Reponse reponse = api.envoyer(jeton, chemin, corps);
        assertThat(reponse.statut()).as("création %s : %s", chemin, reponse.corps()).isEqualTo(201);
        return JsonPath.read(reponse.corps(), "$.id");
    }

    @Quand("{texte} consulte {texte}")
    public void consulter(String profil, String chemin) {
        api.lire(profils.jeton(profil), chemin);
    }

    @Quand("{texte} envoie à {texte} le corps {texte} du jeu {texte}")
    public void envoyer(String profil, String chemin, String pointeur, String jeu) {
        api.envoyer(profils.jeton(profil), chemin, JeuDeDonnees.charger(jeu).json(pointeur));
    }

    @Alors("la réponse a le statut {int}")
    public void laReponseALeStatut(int statut) {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(statut);
    }

    @Alors("la réponse est refusée avec le code {texte}")
    public void laReponseEstRefuseeAvecLeCode(String code) {
        assertThat(monde.derniere().corps()).contains(code);
    }

    /** Un nombre se compare en valeur : 310, 310.0 et 310.000 (colonne NUMERIC) disent la même chose au client. */
    @Et("le champ {texte} vaut {texte}")
    public void leChampVaut(String chemin, String valeur) {
        Object lu = JsonPath.read(monde.derniere().corps(), chemin);
        String attendu = monde.remplir(valeur);
        if (lu instanceof Number nombre && attendu.matches("-?\\d+(\\.\\d+)?")) {
            assertThat(new BigDecimal(nombre.toString())).isEqualByComparingTo(attendu);
            return;
        }
        assertThat(String.valueOf(lu)).isEqualTo(attendu);
    }

    @Et("le champ {texte} compte {int} élément(s)")
    public void leChampCompte(String chemin, int nombre) {
        assertThat(JsonPath.<List<Object>>read(monde.derniere().corps(), chemin)).hasSize(nombre);
    }

    /** Fichier rendu (CSV…) : le texte attendu y figure tel quel, gabarits remplis. */
    @Et("la réponse contient {texte}")
    public void laReponseContient(String texte) {
        assertThat(monde.derniere().corps()).contains(monde.remplir(texte));
    }

    @Et("la réponse ne contient pas {texte}")
    public void laReponseNeContientPas(String texte) {
        assertThat(monde.derniere().corps()).doesNotContain(texte);
    }
}
