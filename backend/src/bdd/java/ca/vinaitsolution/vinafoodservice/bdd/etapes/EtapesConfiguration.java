package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Profils;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Configuration du tenant et multi-tenant (ENF-05, ENF-24, ENF-34, ENF-35 ; ADR 0004, 0005, 0011). Jeu : {@code configuration.json}. */
public class EtapesConfiguration {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("configuration");
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String GESTIONNAIRE = "gestionnaire de contrats";
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private final EtapesCommunes communes;
    private final UUID autreTenant = UUID.randomUUID();

    public EtapesConfiguration(Monde monde, Api api, Profils profils, EtapesCommunes communes) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
        this.communes = communes;
    }

    @Étantdonné("la gestionnaire de contrats lit un site du tenant de référence")
    public void lireUnSite() {
        api.lire(profils.jeton(GESTIONNAIRE), "/api/v1/installations/${installation CAMP-NORD}/lieux-stockage");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
    }

    @Quand("la même gestionnaire, affectée aussi à un autre tenant, ouvre ce site avec son jeton de cet autre tenant")
    public void ouvrirDepuisLAutreTenant() {
        api.lire(profils.jetonAilleurs(GESTIONNAIRE, autreTenant), "/api/v1/installations/${installation CAMP-NORD}/lieux-stockage");
    }

    @Quand("la même gestionnaire consulte les sites depuis l'autre tenant")
    public void sitesDepuisLAutreTenant() {
        api.lire(profils.jetonAilleurs(GESTIONNAIRE, autreTenant), "/api/v1/installations");
    }

    @Alors("elle ne voit aucun site du premier tenant")
    public void aucunSite() {
        assertThat(monde.derniere().statut()).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$[*].id")).doesNotContain(monde.identifiant("installation CAMP-NORD"),
                monde.identifiant("installation CHANTIER-EST"));
    }

    @Quand("une gestionnaire d'un tenant jamais inscrit consulte les sites")
    public void tenantNonInscrit() {
        api.lire(profils.jetonNonInscrit(GESTIONNAIRE), "/api/v1/installations");
    }

    @Quand("l'opératrice de la plateforme consulte le registre des tenants")
    public void registreDesTenants() {
        api.lire(profils.jetonOperatrice(), "/api/v1/plateforme/locataires");
    }

    @Quand("l'opératrice de la plateforme tente de consulter les sites d'un tenant")
    public void operatriceConsulteLesSites() {
        api.lire(profils.jetonOperatrice(), "/api/v1/installations");
    }

    @Alors("l'accès lui est refusé")
    public void lAccesEstRefuse() {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isIn(401, 403);
    }

    @Étantdonné("la pilote crée le catalogue du jeu, sa valeur et la correspondance du code source")
    public void creerLeCatalogue() {
        JsonNode jeu = JEU.noeud("/catalogue");
        String catalogue = communes.creer(pilote(), CATALOGUES, "{\"code\": \"" + jeu.get("code").asString() + "\", \"libelles\": {\"fr-CA\": \""
                + jeu.get("code").asString() + "\"}}");
        monde.retenir("catalogue", catalogue);
        monde.retenir("valeur", valeur(jeu.get("valeur").asString()));
        monde.retenir("correspondance", communes.creer(pilote(), CATALOGUES + "/" + catalogue + "/correspondances", correspondance("${valeur}")));
    }

    private String valeur(String code) {
        return communes.creer(pilote(), CATALOGUES + "/${catalogue}/valeurs", "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code
                + "\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}");
    }

    private String correspondance(String valeur) {
        JsonNode jeu = JEU.noeud("/catalogue");
        return "{\"systemeSource\": \"" + jeu.get("systemeSource").asString() + "\", \"codeSource\": \"" + jeu.get("codeSource").asString()
                + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}";
    }

    @Quand("la pilote crée une seconde correspondance pour le même code source")
    public void secondeCorrespondance() {
        api.envoyer(pilote(), CATALOGUES + "/${catalogue}/correspondances", correspondance("${valeur}"));
    }

    @Quand("la pilote remplace la correspondance par une nouvelle valeur à la date du jeu")
    public void remplacer() {
        monde.retenir("valeur remplaçante", valeur(JEU.texte("/catalogue/valeurRemplacante")));
        api.envoyer(pilote(), CATALOGUES + "/${catalogue}/correspondances/${correspondance}/remplacement", "{\"valeurId\": \"${valeur remplaçante}\", "
                + "\"date\": \"" + JEU.texte("/catalogue/dateRemplacement") + "\"}");
    }

    @Quand("la pilote ajoute la consigne du jeu à l'aide de l'écran du jeu")
    public void ajouterUneConsigne() {
        api.envoyer(pilote(), "/api/v1/configuration/aides/" + JEU.texte("/aide/ecran"), "{\"blocs\": {\"fr-CA\": [{\"type\": \"PARAGRAPHE\", "
                + "\"texte\": \"" + JEU.texte("/aide/texte") + "\"}]}}");
    }

    @Alors("{texte} lit cette consigne dans l'aide de l'écran")
    public void lireLaConsigne(String profil) {
        api.lire(profils.jeton(profil), "/api/v1/configuration/aides/" + JEU.texte("/aide/ecran"));
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(monde.derniere().corps()).contains(JEU.texte("/aide/texte"));
    }

    @Alors("un autre tenant n'a aucune consigne pour cet écran")
    public void aucuneConsigneAilleurs() {
        api.lire(profils.jetonAilleurs(GESTIONNAIRE, autreTenant), "/api/v1/configuration/aides/" + JEU.texte("/aide/ecran"));
        assertThat(monde.derniere().statut()).isEqualTo(404);
    }

    private String pilote() {
        return profils.jeton("pilote");
    }
}
