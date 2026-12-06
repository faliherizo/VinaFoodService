package ca.vinaitsolution.vinafoodservice.prevision.api;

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

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Popularité relative des plats et ses paramètres, de bout en bout sur PostgreSQL réel (VF-17, EF-23) : six dîners observés la
 * semaine passée au site du jeu d'essai du coût de revient, le sauté (casserole, 30 portions) et le pouding (dessert, 10) offerts
 * ensemble.
 */
class PopulariteControllerTest extends IntegrationPostgres {

    private static final String POPULARITES = "/api/v1/prevision/popularites";
    private static final String PARAMETRES = "/api/v1/prevision/popularite/parametres";
    private static final String NEUTRE = "{\"strategie\": \"parts-observees\", \"fenetreJours\": 60, \"ecartSaisonJours\": 30, "
            + "\"minimumObservations\": 3}";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String conseillere;
    private String lectrice;
    private final UUID diner = UUID.randomUUID();

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        conseillere = Jetons.porteur(jeu.locataire, "prevision.lire", "prevision.parametrer");
        lectrice = Jetons.porteur(jeu.locataire, "prevision.lire");
        IntStream.rangeClosed(1, 6).mapToObj(jours -> horloge.aujourdhui().minusDays(jours)).forEach(jour -> {
            servir(jour, jeu.saute, 30);
            servir(jour, jeu.pouding, 10);
        });
    }

    private void servir(LocalDate jour, UUID recette, int servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", jeu.locataire).param("s", jeu.site).param("jour", jour).param("repas", diner).param("r", recette)
                .param("servie", servies).update();
    }

    @Test
    void doitEstimerLaConfigurationLaPlusObserveeEtPublierSesFacteurs() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId", diner.toString()),
                lectrice);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.strategie").value("parts-observees"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.typesPlatDesignes").value(false))
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andExpect(jsonPath("$.configurations[0].observations").value(6))
                .andExpect(jsonPath("$.popularite.estimee").value(true))
                .andExpect(jsonPath("$.popularite.repli").value(false))
                .andExpect(jsonPath("$.popularite.parts[0].typePlatId").value(jeu.casserole.toString()))
                .andExpect(jsonPath("$.popularite.parts[0].pourcentage").value(75.0))
                .andExpect(jsonPath("$.popularite.facteurs[*].source").value(contains("AUTRES_CHOIX", "SITE", "SAISON", "CONTINGENT",
                        "CEDULE", "HISTORIQUE", "OBSERVATIONS")));
    }

    @Test
    void doitPublierLesTypesDePlatDesignesPourLesRecettes() throws Exception {
        // Arrange
        String pilote = Jetons.porteur(jeu.locataire, "referentiel.lire", "referentiel.administrer");
        String catalogue = JsonPath.read(envoyer(post("/api/v1/referentiels/catalogues"), pilote, "{\"code\": \"types-plat\", "
                + "\"libelles\": {\"fr-CA\": \"Types de plat\"}}").andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
        envoyer(post("/api/v1/referentiels/catalogues/" + catalogue + "/valeurs"), pilote, "{\"code\": \"CASSEROLE\", \"libelles\": "
                + "{\"fr-CA\": \"Plat mijoté\"}, \"effetDu\": \"2020-01-01\"}").andExpect(status().isCreated());
        envoyer(post("/api/v1/referentiels/designations"), pilote, "{\"role\": \"recette.types-plat\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId", diner.toString()),
                lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.typesPlatDesignes").value(true))
                .andExpect(jsonPath("$.typesPlat[0].code").value("CASSEROLE"));
    }

    @Test
    void doitDireNonEstimeeUneConfigurationJamaisObservee() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId", diner.toString())
                .param("jour", horloge.aujourdhui().plusDays(3).toString()).param("typesPlat", jeu.casserole.toString()), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.popularite.estimee").value(false))
                .andExpect(jsonPath("$.popularite.parts", hasSize(0)));
    }

    @Test
    void doitRendreUnRepasJamaisObserveSansPopularite() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId",
                UUID.randomUUID().toString()), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.configurations", hasSize(0)))
                .andExpect(jsonPath("$.popularite").doesNotExist());
    }

    @Test
    void doitRefuserPlusDeHuitTypesOffertsEnsemble() throws Exception {
        // Arrange
        MockHttpServletRequestBuilder requete = get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId",
                diner.toString());
        IntStream.range(0, 9).forEach(rang -> requete.param("typesPlat", UUID.randomUUID().toString()));

        // Act
        ResultActions reponse = envoyer(requete, lectrice);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("prevision.popularite.types-trop-nombreux"));
    }

    @Test
    void doitRendreIntrouvableLaPopulariteDUnSiteInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", UUID.randomUUID().toString()).param("typeRepasId",
                diner.toString()), lectrice);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUnHistoriqueDePlusDeMilleMets() throws Exception {
        // Arrange
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                SELECT :t, gen_random_uuid(), :s, :jour, :repas, gen_random_uuid(), 'Mets', 1, 1, 1, 'essai', now()
                FROM generate_series(1, 1001)
                """).param("t", jeu.locataire).param("s", jeu.site).param("jour", horloge.aujourdhui().minusDays(9))
                .param("repas", diner).update();

        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId", diner.toString()),
                lectrice);

        // Assert
        reponse.andExpect(status().isUnprocessableContent());
    }

    @Test
    void doitRefuserLaPopulariteSansPermissionDeLire() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(POPULARITES).param("siteId", jeu.site.toString()).param("typeRepasId", diner.toString()),
                Jetons.porteur(jeu.locataire, "menu.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitLireLesParametresParDefautALaVersionZero() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), lectrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.strategie").value("parts-observees")).andExpect(jsonPath("$.fenetreJours").value(365))
                .andExpect(jsonPath("$.ecartSaisonJours").value(45)).andExpect(jsonPath("$.minimumObservations").value(5));
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLuePuisRefuserUneVersionDepassee() throws Exception {
        // Arrange
        remplacer("\"0\"", NEUTRE, conseillere).andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions perimee = remplacer("\"0\"", NEUTRE, conseillere);

        // Assert
        perimee.andExpect(status().isConflict());
        envoyer(get(PARAMETRES), lectrice).andExpect(jsonPath("$.fenetreJours").value(60)).andExpect(jsonPath("$.version").value(1));
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'prevision.parametres-popularite.remplacer'").param(jeu.locataire).query(Long.class).single();
        assertThat(consignees).isEqualTo(1L);
    }

    @Test
    void doitRapporterEnsembleLesReglagesInvalides() throws Exception {
        // Act
        ResultActions reponse = remplacer("\"0\"", "{\"strategie\": \"au-hasard\", \"fenetreJours\": 7}", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("strategie", "fenetreJours",
                "ecartSaisonJours", "minimumObservations")));
    }

    @Test
    void doitExigerLaVersionLuePourRemplacerLesParametres() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PARAMETRES), conseillere, NEUTRE);

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserLeParametrageSansPermission() throws Exception {
        // Act
        ResultActions reponse = remplacer("\"0\"", NEUTRE, lectrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions remplacer(String version, String corps, String jeton) throws Exception {
        return envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, version), jeton, corps);
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
