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

/** Configuration du tenant et multi-tenant (EFT-001 à EFT-008 ; EF-016, EF-022 ; B.1.11, B.1.16, B.7.6). Jeu : {@code configuration.json}. */
public class EtapesConfiguration {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("configuration");
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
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

    @Étantdonné("la conseillère crée la fiche d'un patient")
    public void creerUnPatient() {
        JsonNode patient = JEU.noeud("/patient");
        monde.retenir("patient", communes.creer(profils.jeton("pharmacienne ATB"), "/api/v1/patients", "{\"nom\": \"" + patient.get("nom").asString()
                + "\", \"prenom\": \"" + patient.get("prenom").asString() + "\", \"dateNaissance\": \"" + patient.get("dateNaissance").asString()
                + "\", \"identifiants\": []}"));
    }

    @Quand("la même conseillère, affectée aussi à un autre tenant, ouvre la fiche avec son jeton de cet autre tenant")
    public void ouvrirDepuisLAutreTenant() {
        api.lire(profils.jetonAilleurs("pharmacienne ATB", autreTenant), "/api/v1/patients/${patient}");
    }

    @Quand("la même conseillère consulte les installations depuis l'autre tenant")
    public void installationsDepuisLAutreTenant() {
        api.lire(profils.jetonAilleurs("pharmacienne ATB", autreTenant), "/api/v1/installations");
    }

    @Alors("elle ne voit aucune installation du premier tenant")
    public void aucuneInstallation() {
        assertThat(monde.derniere().statut()).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$[*].id")).doesNotContain(monde.identifiant("installation HULL"),
                monde.identifiant("installation GATINEAU"));
    }

    @Quand("une conseillère d'un tenant jamais inscrit consulte les écouteurs HL7")
    public void tenantNonInscrit() {
        api.lire(profils.jetonNonInscrit("pharmacienne ATB"), "/api/v1/integration/ecouteurs");
    }

    @Quand("l'opératrice de la plateforme consulte le registre des tenants")
    public void registreDesTenants() {
        api.lire(profils.jetonOperatrice(), "/api/v1/plateforme/locataires");
    }

    @Quand("l'opératrice de la plateforme tente de consulter les écouteurs HL7")
    public void operatriceConsulteLesCas() {
        api.lire(profils.jetonOperatrice(), "/api/v1/integration/ecouteurs");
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

    @Quand("la pilote compose le tableau de bord du tenant avec les indicateurs du jeu")
    public void composerLeTableauDeBord() {
        api.envoyer(pilote(), "/api/v1/configuration/tableau-de-bord", "{\"indicateurs\": " + JEU.json("/tableauDeBord") + "}");
    }

    @Alors("la session de {texte} présente ces indicateurs, dans l'ordre choisi par le tenant")
    public void laSessionPresente(String profil) {
        api.lire(profils.jeton(profil), "/api/v1/configuration/session");
        List<String> attendus = new java.util.ArrayList<>();
        JEU.noeud("/tableauDeBord").forEach(indicateur -> attendus.add(indicateur.asString()));
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$.indicateurs")).containsExactlyElementsOf(attendus);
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
        api.lire(profils.jetonAilleurs("pharmacienne ATB", autreTenant), "/api/v1/configuration/aides/" + JEU.texte("/aide/ecran"));
        assertThat(monde.derniere().statut()).isEqualTo(404);
    }

    private String pilote() {
        return profils.jeton("pilote");
    }
}
