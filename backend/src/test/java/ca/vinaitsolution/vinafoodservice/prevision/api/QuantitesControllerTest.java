package ca.vinaitsolution.vinafoodservice.prevision.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Quantités recommandées et leurs paramètres, de bout en bout sur PostgreSQL réel (VF-18, EF-25, EF-64) : le jeu d'essai des
 * commandes (20 travailleurs toujours présents, cycle approuvé dès demain dont chaque dîner sert le sauté et le poulet à la crème,
 * deux casseroles) ; les six derniers dîners, 16 présents réels et 20 portions servies (sauté 12, poulet 8), soit 1,25 portion par
 * convive ; 3 portions de sauté laissées en surplus par le dîner d'aujourd'hui.
 */
class QuantitesControllerTest extends IntegrationPostgres {

    private static final String QUANTITES = "/api/v1/prevision/quantites";
    private static final String PARAMETRES = "/api/v1/prevision/quantites/parametres";
    private static final String DEDUIRE = "{\"strategie\": \"consommation-observee\", \"fenetreJours\": 28, \"minimumObservations\": 5, "
            + "\"deduireSurplus\": true}";

    private ApprovisionnementJeuEssai jeu;
    private String conseillere;
    private String chef;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        conseillere = Jetons.porteur(jeu.locataire(), "prevision.lire", "prevision.parametrer");
        chef = Jetons.porteur(jeu.locataire(), "prevision.lire");
        LocalDate aujourdhui = jeu.debut.minusDays(1);
        IntStream.rangeClosed(1, 6).mapToObj(aujourdhui::minusDays).forEach(jour -> {
            servir(jour, jeu.cout.saute, 12);
            servir(jour, jeu.cout.pouletCreme, 8);
            proprietaire().sql("""
                    INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
                    VALUES (:t, gen_random_uuid(), :s, :jour, :repas, 16, 'essai', now())
                    """).param("t", jeu.locataire()).param("s", jeu.cout.site).param("jour", jour).param("repas", jeu.diner).update();
        });
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Sauté', 3, :limite, gen_random_uuid(), 'Chambre froide', 'essai',
                        now())
                """).param("t", jeu.locataire()).param("s", jeu.cout.site).param("jour", aujourdhui).param("repas", jeu.diner)
                .param("r", jeu.cout.saute).param("limite", jeu.debut.plusDays(1)).update();
    }

    private void servir(LocalDate jour, UUID recette, int servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 20, 20, :servie, 'essai', now())
                """).param("t", jeu.locataire()).param("s", jeu.cout.site).param("jour", jour).param("repas", jeu.diner)
                .param("r", recette).param("servie", servies).update();
    }

    private MockHttpServletRequestBuilder quantitesDuDiner() {
        return get(QUANTITES).param("siteId", jeu.cout.site.toString()).param("typeRepasId", jeu.diner.toString())
                .param("jour", jeu.debut.toString());
    }

    @Test
    void doitRecommanderLesMetsDuMenuApprouveEtLesExpliquer() throws Exception {
        // Act
        ResultActions reponse = envoyer(quantitesDuDiner(), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.strategie").value("consommation-observee"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.menuPublie").value(true))
                .andExpect(jsonPath("$.frequentation.prevision").value(16))
                .andExpect(jsonPath("$.popularite.estimee").value(true))
                .andExpect(jsonPath("$.mets[*].recetteId").value(contains(jeu.cout.saute.toString(), jeu.cout.pouletCreme.toString())))
                .andExpect(jsonPath("$.mets[0].nom").value("Sauté"))
                .andExpect(jsonPath("$.mets[0].auMenu").value(true))
                .andExpect(jsonPath("$.mets[0].quantite.portions").value(10))
                .andExpect(jsonPath("$.mets[0].quantite.part").value(50.0))
                .andExpect(jsonPath("$.mets[0].quantite.repli").value(false))
                .andExpect(jsonPath("$.mets[0].quantite.facteurs[*].source").value(contains("FREQUENTATION", "POPULARITE", "CONSOMMATION",
                        "SURPLUS")))
                .andExpect(jsonPath("$.mets[0].quantite.facteurs[2].valeur").value(1.25))
                .andExpect(jsonPath("$.mets[0].quantite.facteurs[3].valeur").value(3))
                .andExpect(jsonPath("$.mets[0].quantite.facteurs[3].retenu").value(false));
    }

    @Test
    void doitAjouterLesMetsDemandesApresCeuxDuMenu() throws Exception {
        // Act
        ResultActions reponse = envoyer(quantitesDuDiner().param("recettes", jeu.cout.pouding.toString(), jeu.cout.saute.toString()),
                chef);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.mets", hasSize(3)))
                .andExpect(jsonPath("$.mets[2].nom").value("Pouding")).andExpect(jsonPath("$.mets[2].auMenu").value(false))
                .andExpect(jsonPath("$.mets[2].typePlatId").value(jeu.cout.dessert.toString()));
    }

    @Test
    void doitDeduireLesSurplusUneFoisLeParametreRemplace() throws Exception {
        // Arrange
        remplacer("\"0\"", DEDUIRE, conseillere).andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reponse = envoyer(quantitesDuDiner(), chef);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.deduireSurplus").value(true))
                .andExpect(jsonPath("$.mets[0].quantite.portions").value(7))
                .andExpect(jsonPath("$.mets[0].quantite.facteurs[3].effet").value(-3));
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'prevision.parametres-quantites.remplacer'").param(jeu.locataire()).query(Long.class).single();
        assertThat(consignees).isEqualTo(1L);
    }

    @Test
    void doitRefuserPlusDeTrenteMetsDemandes() throws Exception {
        // Arrange
        MockHttpServletRequestBuilder requete = quantitesDuDiner();
        IntStream.range(0, 31).forEach(rang -> requete.param("recettes", UUID.randomUUID().toString()));

        // Act
        ResultActions reponse = envoyer(requete, chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("recettes"))
                .andExpect(jsonPath("$.erreurs[0].code").value("prevision.quantites.mets-trop-nombreux"));
    }

    @Test
    void doitRendreIntrouvableUnSiteInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(QUANTITES).param("siteId", UUID.randomUUID().toString())
                .param("typeRepasId", jeu.diner.toString()), chef);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLesQuantitesSansPermissionDeLire() throws Exception {
        // Act
        ResultActions reponse = envoyer(quantitesDuDiner(), Jetons.porteur(jeu.locataire(), "production.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitLireLesParametresParDefautALaVersionZero() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), chef);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.strategie").value("consommation-observee")).andExpect(jsonPath("$.fenetreJours").value(56))
                .andExpect(jsonPath("$.minimumObservations").value(5)).andExpect(jsonPath("$.deduireSurplus").value(false));
    }

    @Test
    void doitRefuserUneVersionDepassee() throws Exception {
        // Arrange
        remplacer("\"0\"", DEDUIRE, conseillere).andExpect(status().isNoContent());

        // Act
        ResultActions perimee = remplacer("\"0\"", DEDUIRE, conseillere);

        // Assert
        perimee.andExpect(status().isConflict());
    }

    @Test
    void doitRapporterEnsembleLesReglagesInvalides() throws Exception {
        // Act
        ResultActions reponse = remplacer("\"0\"", "{\"strategie\": \"au-hasard\", \"fenetreJours\": 400}", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("strategie", "fenetreJours",
                "minimumObservations", "deduireSurplus")));
    }

    @Test
    void doitExigerLaVersionLuePourRemplacerLesParametres() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PARAMETRES), conseillere, DEDUIRE);

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserLeParametrageAuChef() throws Exception {
        // Act
        ResultActions reponse = remplacer("\"0\"", DEDUIRE, chef);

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
