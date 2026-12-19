package ca.vinaitsolution.vinafoodservice.production.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Registre de production tenu hors ligne sur la tablette, de bout en bout sur PostgreSQL réel (VF-40 ; EF-38, ENF-15 ; ADR 0168) :
 * journée du site dans les données téléchargées, portions et surplus rejoués par les commandes du module, production saisie par une
 * autre personne après la lecture rendue en conflit, jamais écrasée.
 */
class ProductionHorsLigneTest extends IntegrationPostgres {

    private static final String PRODUCTION = "/api/v1/production";
    private static final String LOTS = "/api/v1/synchronisation/lots";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String chef;
    private String tablette;
    private String site;
    private String diner;
    private String lieu;
    private LocalDate aujourdhui;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire, "production.lire", "production.enregistrer", "organisation.lire", "organisation.administrer",
                "referentiel.lire", "referentiel.administrer");
        tablette = Jetons.porteur(jeu.locataire, "synchronisation.synchroniser", "production.lire", "production.enregistrer");
        site = jeu.site.toString();
        aujourdhui = horloge.aujourdhui();
        diner = valeurDesignee("production.types-repas", "DINER");
        lieu = idCree(envoyer(post("/api/v1/installations/" + site + "/lieux-stockage"), chef,
                "{\"code\": \"FROID\", \"nom\": \"Chambre froide\"}"));
        envoyer(put(PRODUCTION + "/productions"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + aujourdhui + "\", \"typeRepasId\": \""
                + diner + "\", \"lignes\": [{\"recetteId\": \"" + jeu.pouletCreme + "\", \"planifiee\": 60}]}")
                .andExpect(status().isNoContent());
    }

    @Test
    void doitJoindreLaJourneeEtLesLieuxDuSiteAQuiEnregistreLaProduction() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/synchronisation/sites/" + site + "/paquet"), tablette);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.production.jour").value(aujourdhui.toString()))
                .andExpect(jsonPath("$.production.seuilEcartPourcentage").value(10))
                .andExpect(jsonPath("$.production.typesRepas[0].id").value(diner))
                .andExpect(jsonPath("$.production.productions", hasSize(1)))
                .andExpect(jsonPath("$.production.productions[0].nomMets").value("Poulet à la crème"))
                .andExpect(jsonPath("$.production.productions[0].planifiee").value(60.0))
                .andExpect(jsonPath("$.production.productions[0].produite", nullValue()))
                .andExpect(jsonPath("$.production.productions[0].saisieLe", notNullValue()))
                .andExpect(jsonPath("$.lieux[0].id").value(lieu))
                .andExpect(jsonPath("$.congelation", nullValue()))
                .andExpect(jsonPath("$.denreesLot", nullValue()));
    }

    @Test
    void doitAppliquerLesPortionsPuisLesRendreDoublonAuRejeu() throws Exception {
        // Arrange
        UUID cle = UUID.randomUUID();
        String saisie = production(cle, "58", "50", Instant.now());

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(saisie));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        envoyer(post(LOTS), tablette, lot(saisie)).andExpect(jsonPath("$.resultats[0].statut").value("DOUBLON"));
        envoyer(get(PRODUCTION + "/journee").param("siteId", site).param("jour", aujourdhui.toString()), chef)
                .andExpect(jsonPath("$.productions[0].produite").value(58.0))
                .andExpect(jsonPath("$.productions[0].servie").value(50.0));
    }

    @Test
    void doitRendreEnConflitUneProductionSaisieParUneAutrePersonneApresLaLecture() throws Exception {
        // Arrange
        Instant lu = Instant.now().minusSeconds(60);
        envoyer(put(PRODUCTION + "/productions"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + aujourdhui + "\", \"typeRepasId\": \""
                + diner + "\", \"lignes\": [{\"recetteId\": \"" + jeu.pouletCreme + "\", \"planifiee\": 60, \"produite\": 61}]}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(production(UUID.randomUUID(), "58", null, lu)));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("CONFLIT"))
                .andExpect(jsonPath("$.resultats[0].code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.resultats[0].conflit.modifieLe", notNullValue()));
        envoyer(get(PRODUCTION + "/journee").param("siteId", site).param("jour", aujourdhui.toString()), chef)
                .andExpect(jsonPath("$.productions[0].produite").value(61.0));
        envoyer(post(LOTS), tablette, lot(production(UUID.randomUUID(), "58", null, Instant.now())))
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
    }

    @Test
    void doitRefuserDesPortionsInvalidesParLaCommandeDuModule() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(production(UUID.randomUUID(), "58", "70", Instant.now())));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("REFUSEE"))
                .andExpect(jsonPath("$.resultats[0].code", notNullValue()));
    }

    @Test
    void doitInscrireUnSurplusDuJour() throws Exception {
        // Arrange
        String surplus = "{\"operationId\": \"" + UUID.randomUUID() + "\", \"type\": \"SURPLUS_REPAS\", \"saisieLe\": \"" + Instant.now()
                + "\", \"surplus\": {\"siteId\": \"" + site + "\", \"jour\": \"" + aujourdhui + "\", \"typeRepasId\": \"" + diner
                + "\", \"recetteId\": \"" + jeu.pouletCreme + "\", \"portions\": 8, \"lieuId\": \"" + lieu + "\"}}";

        // Act
        ResultActions reponse = envoyer(post(LOTS), tablette, lot(surplus));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        envoyer(get(PRODUCTION + "/surplus").param("siteId", site).param("jour", aujourdhui.toString()), chef)
                .andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].portions").value(contains(8)));
    }

    @Test
    void doitRefuserLaSaisieDUnSiteHorsDeLaPorteeDEnregistrement() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "synchronisation.synchroniser", "production.enregistrer");

        // Act
        ResultActions reponse = envoyer(post(LOTS), limite, lot(production(UUID.randomUUID(), "58", null, Instant.now())));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("REFUSEE"));
    }

    private String production(UUID cle, String produite, String servie, Instant lu) {
        return "{\"operationId\": \"" + cle + "\", \"type\": \"PRODUCTION_REPAS\", \"saisieLe\": \"" + Instant.now()
                + "\", \"production\": {\"siteId\": \"" + site + "\", \"jour\": \"" + aujourdhui + "\", \"typeRepasId\": \"" + diner
                + "\", \"recetteId\": \"" + jeu.pouletCreme + "\", \"planifiee\": 60, \"produite\": " + produite + ", \"servie\": " + servie
                + ", \"luLe\": \"" + lu + "\"}}";
    }

    private static String lot(String operation) {
        return "{\"operations\": [" + operation + "]}";
    }

    /** Catalogue d'une seule valeur en vigueur, désigné pour le rôle ; rend l'identifiant de la valeur. */
    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), chef, "{\"code\": \"" + role.replace('.', '-')
                + "\", \"libelles\": {\"fr-CA\": \"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), chef, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), chef, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
