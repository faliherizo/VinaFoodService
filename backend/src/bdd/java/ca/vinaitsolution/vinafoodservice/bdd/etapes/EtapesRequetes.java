package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Profils;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import tools.jackson.databind.JsonNode;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Requêtes décrites par les jeux de données ({@code /requetes/<nom>} : {@code methode}, {@code chemin}, {@code corps},
 * {@code entetes}, {@code retenir}) : une préparation ou une action s'écrit en JSON, sans nouvelle étape Java. Une entrée peut être
 * une liste de requêtes, jouées dans l'ordre (préparation en plusieurs appels). Les gabarits {@code ${nom}}, {@code ${aujourdhui+N}}
 * sont remplis par le monde du scénario ; {@code retenir} nomme l'identifiant créé ({@code $.id}) pour les requêtes suivantes.
 */
public class EtapesRequetes {

    private final Monde monde;
    private final Api api;
    private final Profils profils;

    public EtapesRequetes(Monde monde, Api api, Profils profils) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
    }

    @Étantdonné("{texte} a effectué {texte} du jeu {texte}")
    public void aEffectue(String profil, String nom, String jeu) {
        for (JsonNode requete : requetes(jeu, nom)) {
            Monde.Reponse reponse = jouer(profils.jeton(profil), requete);
            assertThat(reponse.statut()).as("%s (%s) : %s", nom, requete.get("chemin").asString(), reponse.corps()).isBetween(200, 299);
        }
    }

    @Quand("{texte} effectue {texte} du jeu {texte}")
    public void effectue(String profil, String nom, String jeu) {
        requetes(jeu, nom).forEach(requete -> jouer(profils.jeton(profil), requete));
    }

    @Quand("{texte} d'un autre tenant effectue {texte} du jeu {texte}")
    public void effectueAilleurs(String profil, String nom, String jeu) {
        UUID autreTenant = UUID.randomUUID();
        Jetons.inscrire(autreTenant);
        requetes(jeu, nom).forEach(requete -> jouer(profils.jetonAilleurs(profil, autreTenant), requete));
    }

    /** Nom affiché d'un profil déjà inscrit (sa première requête l'inscrit) : celui que l'organisme connaît, nommé dans un conflit. */
    @Et("{texte} se nomme {texte} dans l'organisme")
    public void seNomme(String profil, String nom) {
        int inscrits = ContexteBdd.base().sql("UPDATE identite.utilisateur SET nom_affiche = :nom WHERE locataire_id = :t AND sujet = :s")
                .param("nom", nom).param("t", monde.locataire()).param("s", profils.sujet(profil)).update();
        assertThat(inscrits).as("%s doit avoir déjà fait une requête", profil).isEqualTo(1);
    }

    /** Identifiant d'utilisateur d'un profil (inscrit par son jeton), retenu pour les requêtes du jeu : son rattachement, par exemple. */
    @Et("l'identifiant de {texte} est retenu sous {texte}")
    public void retenirIdentifiant(String profil, String nom) {
        profils.jeton(profil);
        UUID utilisateur = ContexteBdd.base().sql("SELECT id FROM identite.utilisateur WHERE locataire_id = :t AND sujet = :s")
                .param("t", monde.locataire()).param("s", profils.sujet(profil)).query(UUID.class).single();
        monde.retenir(nom, utilisateur.toString());
    }

    /** Identifiant du rôle que le jeton d'un profil porte (créé avec lui) : le rattachement d'un profil de composition (VF-52). */
    @Et("le rôle de {texte} est retenu sous {texte}")
    public void retenirRole(String profil, String nom) {
        profils.jeton(profil);
        UUID role = ContexteBdd.base().sql("""
                SELECT a.role_id FROM identite.attribution a JOIN identite.utilisateur u ON u.locataire_id = a.locataire_id
                AND u.id = a.utilisateur_id WHERE a.locataire_id = :t AND u.sujet = :s""")
                .param("t", monde.locataire()).param("s", profils.sujet(profil)).query(UUID.class).single();
        monde.retenir(nom, role.toString());
    }

    @Alors("l'en-tête {texte} vaut {texte}")
    public void lEnteteVaut(String nom, String valeur) {
        assertThat(monde.entete(nom)).as("en-tête %s", nom).contains(valeur);
    }

    /** Délai annoncé (secondes restantes de la fenêtre) : sa valeur exacte dépend du temps écoulé depuis l'ouverture de la fenêtre. */
    @Alors("l'en-tête {texte} annonce un délai d'au plus {int} secondes")
    public void lEnteteAnnonceUnDelai(String nom, int maximum) {
        assertThat(monde.entete(nom)).as("en-tête %s", nom).map(Integer::parseInt).hasValueSatisfying(secondes ->
                assertThat(secondes).isBetween(1, maximum));
    }

    @Et("l'erreur nomme le champ {texte} avec le code {texte}")
    public void lErreurNommeLeChamp(String champ, String code) {
        List<Map<String, Object>> erreurs = JsonPath.read(monde.derniere().corps(), "$.erreurs");
        assertThat(erreurs).as(monde.derniere().corps()).anySatisfy(erreur -> {
            assertThat(erreur.get("champ")).isEqualTo(champ);
            assertThat(erreur.get("code")).isEqualTo(code);
        });
    }

    private Monde.Reponse jouer(String jeton, JsonNode requete) {
        Map<String, String> entetes = new LinkedHashMap<>();
        if (requete.has("entetes")) {
            requete.get("entetes").properties().forEach(entete -> entetes.put(entete.getKey(), entete.getValue().asString()));
        }
        Monde.Reponse reponse = api.executer(jeton, new Api.Requete(requete.get("methode").asString(), requete.get("chemin").asString(),
                corps(requete), entetes, binaire(requete)));
        if (requete.has("retenir") && reponse.statut() >= 200 && reponse.statut() < 300) {
            retenir(requete.get("retenir"), reponse);
        }
        return reponse;
    }

    /** Corps JSON, ou texte brut quand le jeu le donne en chaîne (fichier CSV d'une liste de prix, VF-03). */
    private static String corps(JsonNode requete) {
        if (!requete.has("corps")) {
            return "";
        }
        JsonNode corps = requete.get("corps");
        return corps.isString() ? corps.asString() : corps.toString();
    }

    /** Corps binaire donné en Base64 ({@code corpsBase64}) : une image fictive déposée telle quelle (VF-04b). */
    private static byte[] binaire(JsonNode requete) {
        return requete.has("corpsBase64") ? Base64.getDecoder().decode(requete.get("corpsBase64").asString()) : new byte[0];
    }

    /**
     * {@code "retenir": "nom"} retient {@code $.id} ; {@code {"nom": …, "chemin": "$.elements[0].id"}}, la valeur du chemin. Une
     * réponse qui ne porte pas le chemin (liste vide) ne retient rien : l'étape qui en aurait besoin le signale par son nom.
     */
    private void retenir(JsonNode retenir, Monde.Reponse reponse) {
        String chemin = retenir.isObject() ? retenir.get("chemin").asString() : "$.id";
        String nom = retenir.isObject() ? retenir.get("nom").asString() : retenir.asString();
        try {
            monde.retenir(nom, String.valueOf((Object) JsonPath.read(reponse.corps(), chemin)));
        } catch (PathNotFoundException absent) {
            return;
        }
    }

    private static List<JsonNode> requetes(String jeu, String nom) {
        JsonNode entree = JeuDeDonnees.charger(jeu).noeud("/requetes/" + nom.replace("~", "~0").replace("/", "~1"));
        return entree.isArray() ? entree.valueStream().toList() : List.of(entree);
    }
}
