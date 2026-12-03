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

import static org.assertj.core.api.Assertions.assertThat;

/** Droits, sécurité et traçabilité (EF-014, EF-017, EF-018 ; B.6, B.8, B.9, B.10, B.12, B.14). Jeu : {@code droits.json}. */
public class EtapesDroits {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("droits");
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private final EtapesCommunes communes;

    public EtapesDroits(Monde monde, Api api, Profils profils, EtapesCommunes communes) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
        this.communes = communes;
    }

    @Quand("{texte} tente l'opération {texte}")
    public void tenter(String profil, String operation) {
        executer(profils.jeton(profil), operation);
    }

    private void executer(String jeton, String operation) {
        JsonNode jeu = JEU.noeud("/operations/" + operation);
        String chemin = jeu.get("chemin").asString();
        if ("GET".equals(jeu.get("methode").asString())) {
            api.lire(jeton, chemin);
        } else if (jeu.has("texte")) {
            api.envoyerTexte(jeton, chemin, jeu.get("texte").asString());
        } else {
            api.envoyer(jeton, chemin, jeu.get("corps").toString());
        }
    }

    @Alors("l'opération est {texte}")
    public void lOperationEst(String verdict) {
        int statut = monde.derniere().statut();
        if ("accordée".equals(verdict)) {
            assertThat(statut).as(monde.derniere().corps()).isNotIn(401, 403);
        } else {
            assertThat(statut).as(monde.derniere().corps()).isEqualTo(403);
        }
    }

    @Étantdonné("la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu et lui attribue ce rôle")
    public void attribuerLeRole() {
        String pilote = profils.jeton("pilote");
        JsonNode role = JEU.noeud("/role");
        String roleId = communes.creer(pilote, "/api/v1/acces/roles", role.toString());
        String utilisateur = communes.creer(pilote, "/api/v1/acces/utilisateurs", JEU.json("/utilisateur"));
        monde.retenir("utilisateur", utilisateur);
        monde.retenir("attribution", communes.creer(pilote, "/api/v1/acces/utilisateurs/" + utilisateur + "/attributions", "{\"roleId\": \""
                + roleId + "\"}"));
    }

    @Quand("l'utilisateur du jeu tente l'opération {texte}")
    public void lUtilisateurTente(String operation) {
        executer(profils.jetonDe(JEU.texte("/utilisateur/sujet")), operation);
    }

    @Quand("la pilote retire l'attribution du rôle à l'utilisateur")
    public void retirerLAttribution() {
        assertThat(api.envoyer(profils.jeton("pilote"), "/api/v1/acces/utilisateurs/${utilisateur}/attributions/${attribution}/retrait", "{}")
                .statut()).isBetween(200, 204);
    }

    @Quand("la pilote désactive l'utilisateur")
    public void desactiverLUtilisateur() {
        assertThat(api.envoyer(profils.jeton("pilote"), "/api/v1/acces/utilisateurs/${utilisateur}/desactivation", "{}").statut())
                .isBetween(200, 204);
    }

    @Quand("la pilote crée un catalogue")
    public void creerUnCatalogue() {
        tenter("pilote", "créer un catalogue");
        assertThat(monde.derniere().statut()).isEqualTo(201);
    }

    @Alors("le journal de configuration consigne la création, avec son acteur, et sa chaîne est intègre")
    public void leJournalConsigne() {
        api.lire(profils.jeton("pilote"), "/api/v1/audit/configuration?famille=referentiel.catalogue&debut="
                + java.time.LocalDate.now().minusDays(1) + "&fin=" + java.time.LocalDate.now().plusDays(1));
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(corps, "$.total")).isPositive();
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].acteur")).doesNotContainNull();
        api.lire(profils.jeton("pilote"), "/api/v1/audit/configuration/verification");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(monde.derniere().corps()).contains("true");
    }

    @Étantdonné("la pilote fixe le seuil d'accès anormal du jeu")
    public void fixerLeSeuil() {
        assertThat(api.envoyer(profils.jeton("pilote"), "/api/v1/securite/seuils", "{\"seuil\": " + JEU.texte("/seuilsSecurite/seuil")
                + ", \"fenetreMinutes\": " + JEU.texte("/seuilsSecurite/fenetreMinutes") + "}").statut()).isEqualTo(204);
    }

    @Quand("un même utilisateur démasque des identifiants au-delà du seuil")
    public void demasquerAuDelaDuSeuil() {
        JsonNode patient = JEU.noeud("/patient");
        String id = communes.creer(profils.jeton("pharmacienne ATB"), "/api/v1/patients", "{\"nom\": \"" + patient.get("nom").asString()
                + "\", \"prenom\": \"" + patient.get("prenom").asString() + "\", \"dateNaissance\": \"" + patient.get("dateNaissance").asString()
                + "\", \"identifiants\": [{\"codeType\": \"NAM\", \"valeur\": \"" + patient.get("nam").asString() + "\"}]}");
        api.lire(profils.jeton("pilote"), "/api/v1/patients/" + id);
        String identifiant = JsonPath.read(monde.derniere().corps(), "$.identifiants[0].id");
        for (int rang = 0; rang < JEU.noeud("/seuilsSecurite/demasquages").asInt(); rang++) {
            api.envoyer(profils.jeton("pilote"), "/api/v1/patients/" + id + "/identifiants/" + identifiant + "/demasquage", "{\"motif\": \""
                    + JEU.texte("/motifDemasquage") + "\"}");
        }
    }

    @Alors("un événement de sécurité ouvert est consigné, l'utilisateur en cause nommé")
    public void unEvenementDeSecurite() {
        api.lire(profils.jeton("pilote"), "/api/v1/securite/evenements");
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(corps, "$.total")).isEqualTo(1);
        assertThat(JsonPath.<String>read(corps, "$.elements[0].statut")).isEqualTo("OUVERT");
        assertThat(JsonPath.<String>read(corps, "$.elements[0].acteurEnCause")).isNotBlank();
    }

    @Quand("la pilote fixe les durées de conservation du jeu")
    public void fixerLesDurees() {
        api.envoyer(profils.jeton("pilote"), "/api/v1/retention/politique", "{\"durees\": " + JEU.json("/durees") + "}");
    }

    @Quand("la pilote fixe une durée de conservation hors des bornes de la plateforme")
    public void fixerUneDureeHorsBornes() {
        api.envoyer(profils.jeton("pilote"), "/api/v1/retention/politique", "{\"durees\": " + JEU.json("/dureeHorsBornes") + "}");
    }

    @Alors("la politique de conservation présente ces durées")
    public void laPolitiquePresente() {
        api.lire(profils.jeton("pilote"), "/api/v1/retention/politique");
        String corps = monde.derniere().corps();
        JEU.noeud("/durees").properties().forEach(entree -> assertThat(corps).contains(entree.getKey()).contains(String.valueOf(entree.getValue())));
    }

    @Quand("la pilote demande l'export complet des données du tenant avec un motif")
    public void exporterLeTenant() {
        api.envoyer(profils.jeton("pilote"), "/api/v1/portabilite/exports", "{\"motif\": \"" + JEU.texte("/motifExportComplet") + "\"}");
    }

    @Alors("une archive ZIP est rendue et la demande figure au registre des exports, avec son motif")
    public void uneArchiveEstRendue() {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(monde.derniere().typeContenu()).startsWith("application/zip");
        api.lire(profils.jeton("pilote"), "/api/v1/portabilite/exports");
        assertThat(monde.derniere().corps()).contains(JEU.texte("/motifExportComplet"));
    }
}
