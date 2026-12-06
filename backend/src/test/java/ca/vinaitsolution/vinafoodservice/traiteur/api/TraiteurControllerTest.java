package ca.vinaitsolution.vinafoodservice.traiteur.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Service de traiteur de bout en bout sur PostgreSQL réel : demande, examen, service et sortie d'inventaire (VF-30, EF-57). */
class TraiteurControllerTest extends IntegrationPostgres {

    private static final String TRAITEUR = "/api/v1/traiteur";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final LocalDate service = LocalDate.now(ZoneOffset.UTC).plusDays(10);
    private CoutJeuEssai jeu;
    private String administrateur;
    private String resident;
    private String chef;
    private String gerant;
    private String type;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        administrateur = Jetons.porteur(jeu.locataire, "traiteur.parametrer", "traiteur.lire", "referentiel.lire",
                "referentiel.administrer");
        resident = Jetons.porteur(jeu.locataire, "traiteur.demander");
        chef = Jetons.porteur(jeu.locataire, "traiteur.lire", "traiteur.examiner", "cout.lire");
        gerant = Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "traiteur.lire");
        type = valeurDesignee("traiteur.types", "BUFFET");
    }

    @Test
    void doitRendreAuResidentLesTypesEtLesSitesOuverts() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(TRAITEUR + "/references"), resident);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.typesTraiteur[0].id").value(type))
                .andExpect(jsonPath("$.typesTraiteur[0].enVigueur").value(true))
                .andExpect(jsonPath("$.sites[*].id").value(org.hamcrest.Matchers.hasItem(jeu.site.toString())))
                .andExpect(jsonPath("$.delaiMinimalHeures").value(72))
                .andExpect(jsonPath("$.cataloguesManquants").value(contains("catalogue.unites")));
    }

    @Test
    void doitSuivreUneDemandeDuDepotJusquALaSortieDInventaire() throws Exception {
        // Arrange
        String id = deposer(jeu.site);
        envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef, "{\"decision\": \"ACCEPTER\", \"message\": \"Avec plaisir\","
                + " \"proposition\": [{\"nature\": \"METS\", \"objetId\": \"" + jeu.pouletCreme + "\", \"quantite\": 20},"
                + " {\"nature\": \"DENREE\", \"objetId\": \"" + jeu.poulet + "\", \"quantite\": 2}]}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes/" + id + "/service"), chef);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("SERVIE"))
                .andExpect(jsonPath("$.proposition[*].nom").value(contains("Poulet à la crème", "Poitrine de poulet")))
                .andExpect(jsonPath("$.proposition[1].uniteId").value(jeu.kg.toString()))
                .andExpect(jsonPath("$.coutEstime.estPartiel").value(true))
                .andExpect(jsonPath("$.historique[*].etat").value(contains("SOUMISE", "ACCEPTEE", "SERVIE")))
                .andExpect(jsonPath("$.historique[1].message").value("Avec plaisir"));
        assertThat(quantite(jeu.poulet)).isEqualByComparingTo("-5");
        assertThat(quantite(jeu.lait)).isEqualByComparingTo("-1");
        assertThat(natures()).containsOnly("SORTIE_TRAITEUR");
        envoyer(get(TRAITEUR + "/mes-demandes"), resident).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].etat").value("SERVIE"))
                .andExpect(jsonPath("$.elements[0].nomSite").value("CAMP"))
                .andExpect(jsonPath("$.elements[0].heure").value("12:00"));
    }

    @Test
    void doitPermettreAuResidentDeModifierPuisDAnnulerSaDemande() throws Exception {
        // Arrange
        String id = deposer(jeu.site);
        envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef, "{\"decision\": \"DEMANDER_PRECISION\", \"message\": "
                + "\"Combien de végétariens ?\"}").andExpect(status().isNoContent());
        envoyer(put(TRAITEUR + "/demandes/" + id), resident, besoin(30)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes/" + id + "/annulation"), resident);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$.personnes").value(30))
                .andExpect(jsonPath("$.historique[*].etat").value(contains("SOUMISE", "PRECISION_DEMANDEE", "SOUMISE", "ANNULEE")));
        envoyer(post(TRAITEUR + "/demandes/" + id + "/annulation"), resident).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("traiteur.demande.transition-invalide"));
    }

    @Test
    void doitListerLesDemandesDuSiteEtRefuserAvecUnMotif() throws Exception {
        // Arrange
        String id = deposer(jeu.site);

        // Act
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef,
                "{\"decision\": \"REFUSER\", \"message\": \"Cuisine fermée\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(TRAITEUR + "/demandes").param("siteId", jeu.site.toString()).param("etats", "REFUSEE"), chef)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].etat").value("REFUSEE"))
                .andExpect(jsonPath("$.total").value(1));
        envoyer(get(TRAITEUR + "/mes-demandes"), resident).andExpect(jsonPath("$.elements[0].message").value("Cuisine fermée"));
    }

    @Test
    void doitTaireAuGerantLesDemandesDUnSiteHorsDeSaPortee() throws Exception {
        // Arrange
        String id = deposer(jeu.site);

        // Act
        ResultActions detail = envoyer(get(TRAITEUR + "/demandes/" + id), gerant);

        // Assert
        detail.andExpect(status().isNotFound());
        envoyer(get(TRAITEUR + "/demandes").param("siteId", jeu.site.toString()), gerant).andExpect(status().isNotFound());
        envoyer(get(TRAITEUR + "/demandes").param("siteId", jeu.autreSite.toString()), gerant).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitTaireLaDemandeDUnAutreResidentEtDUnAutreTenant() throws Exception {
        // Arrange
        String id = deposer(jeu.site);
        String voisin = Jetons.porteur(jeu.locataire, "traiteur.demander", "traiteur.lire");
        String ailleurs = Jetons.porteur(UUID.randomUUID(), "traiteur.lire");

        // Act
        ResultActions modification = envoyer(put(TRAITEUR + "/demandes/" + id), voisin, besoin(4));

        // Assert
        modification.andExpect(status().isNotFound());
        envoyer(get(TRAITEUR + "/demandes/" + id), ailleurs).andExpect(status().isNotFound());
    }

    @Test
    void doitMasquerLeCoutAuLecteurSansPermissionDeCout() throws Exception {
        // Arrange
        String id = deposer(jeu.site);
        envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef, "{\"decision\": \"ACCEPTER\", \"proposition\": [{\"nature\": "
                + "\"METS\", \"objetId\": \"" + jeu.saute + "\", \"quantite\": 10}]}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(TRAITEUR + "/demandes/" + id), administrateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.coutEstime").value(nullValue()));
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(jsonPath("$.coutEstime.montant").isNumber());
    }

    @Test
    void doitEstimerUnePropositionEtCataloguerMetsEtDenrees() throws Exception {
        // Act
        ResultActions estimation = envoyer(post(TRAITEUR + "/estimations"), chef, "{\"siteId\": \"" + jeu.site + "\", \"date\": \""
                + service + "\", \"proposition\": [{\"nature\": \"METS\", \"objetId\": \"" + jeu.saute + "\", \"quantite\": 10}]}");

        // Assert
        estimation.andExpect(status().isOk()).andExpect(jsonPath("$.montant").isNumber());
        envoyer(post(TRAITEUR + "/estimations"), chef, "{\"siteId\": \"" + jeu.site + "\", \"date\": \"" + service
                + "\", \"proposition\": [{\"nature\": \"DENREE\", \"objetId\": \"" + jeu.poulet + "\", \"quantite\": 1}]}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.estPartiel").value(true));
        envoyer(get(TRAITEUR + "/mets"), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[*].nom").value(contains("Pouding", "Poulet à la crème", "Sauté")));
        envoyer(get(TRAITEUR + "/denrees").param("texte", "poulet"), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(jeu.poulet.toString()))
                .andExpect(jsonPath("$[0].unitePrincipaleId").value(jeu.kg.toString()));
    }

    @Test
    void doitRapporterLesChampsInvalidesDUnDepot() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes"), resident, "{\"siteId\": \"" + jeu.site + "\", \"typeTraiteurId\": \""
                + type + "\", \"date\": \"" + LocalDate.now(ZoneOffset.UTC) + "\", \"heure\": \"12:00\", \"personnes\": 0, \"lieu\": \"\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("date", "personnes", "lieu")));
    }

    @Test
    void doitParametrerLeDelaiSurLaVersionLue() throws Exception {
        // Arrange
        envoyer(get(TRAITEUR + "/parametres"), administrateur).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.delaiMinimalHeures").value(72));

        // Act
        ResultActions reponse = envoyer(put(TRAITEUR + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), administrateur,
                "{\"delaiMinimalHeures\": 48}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(TRAITEUR + "/parametres"), administrateur).andExpect(jsonPath("$.delaiMinimalHeures").value(48));
        envoyer(put(TRAITEUR + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, "{\"delaiMinimalHeures\": 24}")
                .andExpect(status().isConflict());
        envoyer(put(TRAITEUR + "/parametres"), administrateur, "{\"delaiMinimalHeures\": 24}").andExpect(status().isPreconditionRequired());
        envoyer(put(TRAITEUR + "/parametres").header(HttpHeaders.IF_MATCH, "\"1\""), resident, "{\"delaiMinimalHeures\": 24}")
                .andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserAuResidentLExamenEtAuChefLeDepot() throws Exception {
        // Arrange
        String id = deposer(jeu.site);

        // Act
        ResultActions decision = envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), resident, "{\"decision\": \"ACCEPTER\"}");

        // Assert
        decision.andExpect(status().isForbidden());
        envoyer(post(TRAITEUR + "/demandes"), chef, depot(jeu.site)).andExpect(status().isForbidden());
        envoyer(get(TRAITEUR + "/demandes/" + id), resident).andExpect(status().isForbidden());
    }

    private String deposer(UUID site) throws Exception {
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes"), resident, depot(site)).andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(TRAITEUR + "/demandes/")));
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String depot(UUID site) {
        return "{\"siteId\": \"" + site + "\", " + besoin(12).substring(1);
    }

    private String besoin(int personnes) {
        return "{\"typeTraiteurId\": \"" + type + "\", \"date\": \"" + service + "\", \"heure\": \"12:00\", \"personnes\": " + personnes
                + ", \"lieu\": \"Salle commune\", \"restrictions\": \"Sans arachides\"}";
    }

    private BigDecimal quantite(UUID denree) {
        return proprietaire().sql("SELECT coalesce(sum(quantite), 0) FROM inventaire.mouvement WHERE locataire_id = :t AND denree_id = :d")
                .param("t", jeu.locataire).param("d", denree).query(BigDecimal.class).single();
    }

    private List<Object> natures() {
        return proprietaire().sql("SELECT nature FROM inventaire.mouvement WHERE locataire_id = :t").param("t", jeu.locataire).query()
                .listOfRows().stream().map((Map<String, Object> ligne) -> ligne.get("nature")).toList();
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), administrateur, "{\"code\": \"" + role.replace('.', '-')
                + "\", \"libelles\": {\"fr-CA\": \"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), administrateur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), administrateur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue
                + "\"}").andExpect(status().isNoContent());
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
