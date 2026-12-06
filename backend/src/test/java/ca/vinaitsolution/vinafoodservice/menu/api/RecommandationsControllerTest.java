package ca.vinaitsolution.vinafoodservice.menu.api;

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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Recommandations de menus de bout en bout sur PostgreSQL réel (VF-19 ; EF-26, EF-48, EF-49) : bottin, registre des surplus et cycle
 * réels. Cycle de 7 jours commencé aujourd'hui : au dîner du jour 1, le poulet à la crème (poulet, lait, farine) et le pouding (lait) ;
 * au dîner du jour 2, le sauté (poulet, lait). Remplacer le poulet à la crème par le sauté laisse la farine hors du cycle.
 */
class RecommandationsControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String auteur;
    private String cycle;
    private String diner;
    private LocalDate aujourdhui;

    @BeforeEach
    void preparerLeCycle() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        aujourdhui = horloge.aujourdhui();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "referentiel.lire", "referentiel.administrer");
        diner = valeurDesignee("menu.types-repas", "DINER");
        cycle = idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"" + aujourdhui + "\"}"));
        composer(0, 1, "\"" + jeu.pouletCreme + "\", \"" + jeu.pouding + "\"");
        composer(1, 2, "\"" + jeu.saute + "\"");
    }

    private void composer(int version, int jour, String choix) throws Exception {
        envoyer(put(CYCLES + "/" + cycle + "/repas").header("If-Match", "\"" + version + "\""), auteur, "{\"jour\": " + jour
                + ", \"typeRepasId\": \"" + diner + "\", \"choix\": [" + choix + "], \"motif\": \"Essai\"}").andExpect(status().isNoContent());
    }

    private String recommandations(String strategie) {
        return CYCLES + "/" + cycle + "/recommandations?strategie=" + strategie + "&date=" + aujourdhui + "&horizonJours=7";
    }

    private String cle(String strategie) throws Exception {
        return JsonPath.read(envoyer(get(recommandations(strategie)), auteur).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(), "$.propositions[0].cle");
    }

    private String decision(String strategie, String cle, String verdict, String motif) {
        return "{\"strategie\": \"" + strategie + "\", \"cle\": \"" + cle + "\", \"decision\": \"" + verdict + "\", \"motif\": "
                + (motif == null ? "null" : "\"" + motif + "\"") + ", \"date\": \"" + aujourdhui + "\", \"horizonJours\": 7}";
    }

    @Test
    void doitProposerLeMetsQuiPartageSesDenreesAvecLeCycle() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(recommandations("ingredients-communs")), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""))
                .andExpect(jsonPath("$.strategies", hasSize(3)))
                .andExpect(jsonPath("$.modifiable").value(true))
                .andExpect(jsonPath("$.propositions", hasSize(1)))
                .andExpect(jsonPath("$.propositions[0].remplace.nom").value("Poulet à la crème"))
                .andExpect(jsonPath("$.propositions[0].propose.recetteId").value(jeu.saute.toString()))
                .andExpect(jsonPath("$.propositions[0].datee").value(false))
                .andExpect(jsonPath("$.propositions[0].facteurs[*].code", hasItem("denreesApres")))
                .andExpect(jsonPath("$.facteurs[0].code").value("horizonJours"));
    }

    @Test
    void doitAccepterLaPropositionParLaCommandeDuCycleEtLEnregistrer() throws Exception {
        // Arrange
        String cle = cle("ingredients-communs");

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions").header("If-Match", "\"2\""), auteur,
                decision("ingredients-communs", cle, "ACCEPTEE", null));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""))
                .andExpect(jsonPath("$.version").value(3));
        envoyer(get(CYCLES + "/" + cycle + "/recommandations/decisions"), auteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].decision").value("ACCEPTEE"))
                .andExpect(jsonPath("$.elements[0].remplaceNom").value("Poulet à la crème"))
                .andExpect(jsonPath("$.elements[0].versionCycle").value(3));
        envoyer(get(recommandations("ingredients-communs")), auteur).andExpect(jsonPath("$.propositions", hasSize(0)));
    }

    @Test
    void doitExigerUnMotifPourRefuser() throws Exception {
        // Arrange
        String cle = cle("ingredients-communs");

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions").header("If-Match", "\"2\""), auteur,
                decision("ingredients-communs", cle, "REFUSEE", null));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"));
    }

    @Test
    void doitExigerLaVersionLuePourDecider() throws Exception {
        // Arrange
        String cle = cle("ingredients-communs");

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions"), auteur,
                decision("ingredients-communs", cle, "REFUSEE", "Trop de poulet"));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitDirePerimeeUnePropositionInconnue() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions").header("If-Match", "\"2\""), auteur,
                decision("ingredients-communs", "cle-inconnue", "ACCEPTEE", null));

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitRefuserUnHorizonHorsDeSesBornes() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/recommandations?horizonJours=40"), auteur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("horizonJours"));
    }

    @Test
    void doitProposerAuRegistreLeReemploiDuSurplusDansLeCycle() throws Exception {
        // Arrange
        UUID surplus = surplus(jeu.saute, "Sauté");

        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/reemplois?siteId=" + jeu.site + "&jour=" + aujourdhui), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cycleId").value(cycle))
                .andExpect(jsonPath("$.reemplois[0].surplusId").value(surplus.toString()))
                .andExpect(jsonPath("$.reemplois[0].etat").value("PROPOSE"))
                .andExpect(jsonPath("$.reemplois[0].jourCycle").value(2))
                .andExpect(jsonPath("$.reemplois[0].date").value(aujourdhui.plusDays(1).toString()));
    }

    @Test
    void doitAccepterLeReemploiDateSansModifierLeCycle() throws Exception {
        // Arrange
        surplus(jeu.saute, "Sauté");
        String cle = cle("reemploi-surplus");

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions").header("If-Match", "\"2\""), auteur,
                decision("reemploi-surplus", cle, "ACCEPTEE", null));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.version").value(2));
        envoyer(get("/api/v1/menu/reemplois?siteId=" + jeu.site + "&jour=" + aujourdhui), auteur)
                .andExpect(jsonPath("$.reemplois[0].etat").value("ACCEPTE"));
    }

    @Test
    void doitConseillerDeCongelerUnSurplusSansRepasConvenable() throws Exception {
        // Arrange
        UUID surplus = surplus(jeu.pouding, "Pouding");

        // Act
        ResultActions reponse = envoyer(get(recommandations("reemploi-surplus")), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.propositions", hasSize(0)))
                .andExpect(jsonPath("$.introuvables[0].surplusId").value(surplus.toString()))
                .andExpect(jsonPath("$.introuvables[0].nom").value("Pouding"))
                .andExpect(jsonPath("$.introuvables[0].congelerAvant").value(aujourdhui.plusDays(3).toString()));
    }

    @Test
    void doitComparerLesMetsAppreciesSurLesPortionsServies() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(recommandations("mets-apprecies")), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.strategie").value("mets-apprecies"))
                .andExpect(jsonPath("$.facteurs[*].code", hasItem("saisonJours")));
    }

    @Test
    void doitNeRienProposerPourUnCycleVide() throws Exception {
        // Arrange
        String vide = idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle vide\", "
                + "\"dureeJours\": 7, \"debut\": \"" + aujourdhui + "\"}"));

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + vide + "/recommandations?strategie=ingredients-communs"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.propositions", hasSize(0)));
    }

    @Test
    void doitTaireLeRegistreDUnSiteHorsPortee() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/reemplois?siteId=" + jeu.site + "&jour=" + aujourdhui),
                Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "menu.lire"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLesRecommandationsDUnCycleDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/recommandations"), Jetons.porteur(UUID.randomUUID(), "menu.lire"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserDeDeciderSansPermissionDEcrire() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/recommandations/decisions").header("If-Match", "\"2\""),
                Jetons.porteur(jeu.locataire, "menu.lire"), decision("ingredients-communs", "cle", "ACCEPTEE", null));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private UUID surplus(UUID recette, String nom) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le)
                VALUES (:t, :id, :s, :jour, :repas, :r, :nom, 12, :limite, gen_random_uuid(), 'Chambre froide', 'essai', now())
                """).param("t", jeu.locataire).param("id", id).param("s", jeu.site).param("jour", aujourdhui)
                .param("repas", UUID.fromString(diner)).param("r", recette).param("nom", nom).param("limite", aujourdhui.plusDays(3))
                .update();
        return id;
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), auteur, "{\"code\": \"" + role.replace('.', '-') + "\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue d'essai\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), auteur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), auteur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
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
