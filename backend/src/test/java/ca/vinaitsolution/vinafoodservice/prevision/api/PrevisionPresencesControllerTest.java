package ca.vinaitsolution.vinafoodservice.prevision.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prévision expliquée, présences réelles, facteurs et paramètres de bout en bout sur PostgreSQL réel (VF-16). */
class PrevisionPresencesControllerTest extends IntegrationPostgres {

    private static final String PREVISION = "/api/v1/prevision";
    private static final String FACTEURS = PREVISION + "/facteurs";
    private static final String PARAMETRES = PREVISION + "/parametres";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String CONTINGENTS = PREVISION + "/contingents";

    private final UUID locataire = UUID.randomUUID();
    private final String conseillere = Jetons.porteur(locataire, "prevision.lire", "prevision.ecrire", "prevision.presences.saisir",
            "prevision.parametrer", "organisation.lire", "organisation.administrer", "referentiel.lire", "referentiel.administrer");
    private final String lectrice = Jetons.porteur(locataire, "prevision.lire");
    private final LocalDate hier = LocalDate.now(ZoneOffset.UTC).minusDays(1);

    @Test
    void doitSaisirLeReelPuisLeRendreDansLaPrevisionAvecSonEcart() throws Exception {
        // Arrange
        String camp = campAvecContingent();
        String diner = typeDesigne("prevision.types-repas", "DINER");
        remplacerParametres("\"0\"", "{\"strategie\": \"contingents\", \"fenetreJours\": 28, \"minimumObservations\": 5}")
                .andExpect(status().isNoContent());
        saisir(presence(camp, hier.toString(), diner, 100), conseillere).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/previsions").param("siteId", camp).param("du", hier.toString())
                .param("au", hier.toString()), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.strategie").value("contingents"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.typesRepasDesignes").value(true))
                .andExpect(jsonPath("$.lignes", hasSize(1)))
                .andExpect(jsonPath("$.lignes[0].typeRepasId").value(diner))
                .andExpect(jsonPath("$.lignes[0].reel").value(100))
                .andExpect(jsonPath("$.lignes[0].ecart").value(100 - JsonPath.<Integer>read(contenu(reponse), "$.lignes[0].prevision")))
                .andExpect(jsonPath("$.lignes[0].facteurs[0].source").value("CEDULES"));
    }

    @Test
    void doitSignalerQuAucunTypeDeRepasNEstDesigne() throws Exception {
        // Arrange
        String camp = site("CAMP");

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/previsions").param("siteId", camp).param("du", hier.toString())
                .param("au", hier.toString()), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.strategie").value("correction-ecarts"))
                .andExpect(jsonPath("$.typesRepasDesignes").value(false))
                .andExpect(jsonPath("$.lignes", hasSize(0)));
    }

    @Test
    void doitRefuserUnePeriodeDePrevisionTropLongue() throws Exception {
        // Arrange
        String camp = site("CAMP");

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/previsions").param("siteId", camp).param("du", "2026-11-01")
                .param("au", "2026-12-02"), conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("prevision.periode-invalide"));
    }

    @Test
    void doitRendreIntrouvableLaPrevisionDUnSiteInconnu() throws Exception {
        // Arrange
        String inconnu = UUID.randomUUID().toString();

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/previsions").param("siteId", inconnu).param("du", "2026-11-16")
                .param("au", "2026-11-16"), conseillere);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvablesLesFacteursDUnSiteInconnu() throws Exception {
        // Arrange
        String inconnu = UUID.randomUUID().toString();

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/facteurs").param("siteId", inconnu).param("du", "2026-11-01")
                .param("au", "2026-11-30"), conseillere);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRapporterEnsembleLesChampsInvalidesDUneSaisieDuReel() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PREVISION + "/presences-reelles"), conseillere, "{\"nombre\": -1}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("siteId", "jour", "typeRepasId", "nombre")));
    }

    @Test
    void doitRefuserLaSaisieDuReelSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = saisir(presence(UUID.randomUUID().toString(), hier.toString(), UUID.randomUUID().toString(), 10),
                lectrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitListerLesTypesDesignes() throws Exception {
        // Arrange
        typeDesigne("prevision.types-travaux", "ARRET_PLANIFIE");

        // Act
        ResultActions reponse = envoyer(get(PREVISION + "/types"), lectrice);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.repas", hasSize(0)))
                .andExpect(jsonPath("$.travaux[0].code").value("ARRET_PLANIFIE"))
                .andExpect(jsonPath("$.travaux[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.evenements", hasSize(0)));
    }

    @Test
    void doitDeclarerListerPuisRetirerUnFacteur() throws Exception {
        // Arrange
        String camp = site("CAMP");
        String arret = typeDesigne("prevision.types-travaux", "ARRET_PLANIFIE");
        ResultActions creation = declarer(camp, arret, conseillere);
        creation.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(FACTEURS + "/")));
        String facteur = JsonPath.read(contenu(creation), "$.id");
        envoyer(get(FACTEURS).param("siteId", camp).param("du", "2026-12-01").param("au", "2026-12-31"), lectrice)
                .andExpect(jsonPath("$[0].id").value(facteur))
                .andExpect(jsonPath("$[0].nature").value("TRAVAUX"))
                .andExpect(jsonPath("$[0].effetPourcentage").value(-40))
                .andExpect(jsonPath("$[0].du").value("2026-12-10"));

        // Act
        ResultActions retrait = envoyer(delete(FACTEURS + "/" + facteur), conseillere);

        // Assert
        retrait.andExpect(status().isNoContent());
        envoyer(delete(FACTEURS + "/" + facteur), conseillere).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("prevision.facteur.introuvable"));
    }

    @Test
    void doitRendreIntrouvableLeFacteurDUnAutreTenant() throws Exception {
        // Arrange
        String facteur = JsonPath.read(contenu(declarer(site("CAMP"), typeDesigne("prevision.types-travaux", "ARRET"), conseillere)),
                "$.id");

        // Act
        ResultActions reponse = envoyer(delete(FACTEURS + "/" + facteur), Jetons.porteur(UUID.randomUUID(), "prevision.ecrire"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRapporterLesChampsInvalidesDUnFacteur() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(FACTEURS), conseillere, "{\"nature\": \"TRAVAUX\", \"effetPourcentage\": 300, "
                + "\"description\": \"x\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("siteId", "typeId", "du", "au", "effetPourcentage",
                        "description")));
    }

    @Test
    void doitLireLesParametresParDefautAvecLeurVersion() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), lectrice);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.strategie").value("correction-ecarts"))
                .andExpect(jsonPath("$.fenetreJours").value(28))
                .andExpect(jsonPath("$.minimumObservations").value(5));
    }

    @Test
    void doitRemplacerLesParametresEtLeConsignerAuJournal() throws Exception {
        // Act
        ResultActions reponse = remplacerParametres("\"0\"", "{\"strategie\": \"contingents\", \"fenetreJours\": 14, "
                + "\"minimumObservations\": 3}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(PARAMETRES), lectrice).andExpect(jsonPath("$.strategie").value("contingents"))
                .andExpect(jsonPath("$.fenetreJours").value(14));
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'prevision.parametres.remplacer'").param(locataire).query(Long.class).single();
        assertThat(consignees).isEqualTo(1L);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepasseeEnNommantLAuteur() throws Exception {
        // Arrange
        String reglage = "{\"strategie\": \"contingents\", \"fenetreJours\": 14, \"minimumObservations\": 3}";
        remplacerParametres("\"0\"", reglage).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = remplacerParametres("\"0\"", reglage);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").isNotEmpty());
    }

    @Test
    void doitExigerLaVersionLuePourRemplacerLesParametres() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PARAMETRES), conseillere, "{\"strategie\": \"contingents\", \"fenetreJours\": 14, "
                + "\"minimumObservations\": 3}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRapporterLesChampsInvalidesDesParametres() throws Exception {
        // Act
        ResultActions reponse = remplacerParametres("\"0\"", "{\"strategie\": \"meteo\", \"fenetreJours\": 5, "
                + "\"minimumObservations\": 0}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("strategie", "fenetreJours", "minimumObservations")));
    }

    @Test
    void doitRefuserLeRemplacementDesParametresSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire,
                "prevision.lire", "prevision.ecrire")).header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON)
                .content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions remplacerParametres(String version, String corps) throws Exception {
        return mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, conseillere).header(HttpHeaders.IF_MATCH, version)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions saisir(String presence, String jeton) throws Exception {
        return envoyer(put(PREVISION + "/presences-reelles"), jeton, presence);
    }

    private static String presence(String site, String jour, String type, int nombre) {
        return "{\"siteId\": \"" + site + "\", \"jour\": \"" + jour
                + "\", \"typeRepasId\": \"" + type + "\", \"nombre\": " + nombre + "}";
    }

    private ResultActions declarer(String site, String type, String jeton) throws Exception {
        return envoyer(post(FACTEURS), jeton, "{\"siteId\": \"" + site + "\", \"nature\": \"TRAVAUX\", \"typeId\": \"" + type
                + "\", \"du\": \"2026-12-10\", \"au\": \"2026-12-12\", \"effetPourcentage\": -40, "
                + "\"description\": \"Arrêt planifié de l'usine\"}");
    }

    private String campAvecContingent() throws Exception {
        String camp = site("CAMP");
        String contingent = idCree(envoyer(post(CONTINGENTS), conseillere, "{\"nom\": \"Équipe A\", \"effectif\": 120}"));
        envoyer(post(CONTINGENTS + "/" + contingent + "/cedules"), conseillere, "{\"siteId\": \"" + camp
                + "\", \"joursPresents\": 14, \"joursAbsents\": 7, \"premiereArrivee\": \"2026-11-02\"}")
                .andExpect(status().isCreated());
        return camp;
    }

    private String site(String code) throws Exception {
        return idCree(envoyer(post("/api/v1/installations"), conseillere, "{\"code\": \"" + code + "\", \"nom\": \"Site " + code
                + "\"}"));
    }

    /** Catalogue d'une seule valeur en vigueur, désigné pour le rôle ; rend l'identifiant de la valeur. */
    private String typeDesigne(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), conseillere, "{\"code\": \"" + role.replace('.', '-')
                + "\", \"libelles\": {\"fr-CA\": \"Types\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), conseillere, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), conseillere, "{\"role\": \"" + role + "\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String contenu(ResultActions reponse) throws Exception {
        return reponse.andReturn().getResponse().getContentAsString();
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
