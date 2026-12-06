package ca.vinaitsolution.vinafoodservice.production.api;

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

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Production, surplus, pertes et paramètres de bout en bout sur PostgreSQL réel (VF-13 ; EF-45, EF-46, EF-50, EF-63). */
class ProductionControllerTest extends IntegrationPostgres {

    private static final String PRODUCTION = "/api/v1/production";
    private static final String PERTES = PRODUCTION + "/pertes";
    private static final String PARAMETRES = PRODUCTION + "/parametres";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final LocalDate hier = LocalDate.now(ZoneOffset.UTC).minusDays(1);
    private CoutJeuEssai jeu;
    private String chef;
    private String lecteur;
    private String site;
    private String diner;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        chef = Jetons.porteur(jeu.locataire, "production.lire", "production.enregistrer", "production.parametrer", "cout.lire",
                "organisation.lire", "organisation.administrer", "referentiel.lire", "referentiel.administrer");
        lecteur = Jetons.porteur(jeu.locataire, "production.lire");
        site = jeu.site.toString();
        diner = valeurDesignee("production.types-repas", "DINER");
    }

    @Test
    void doitRendreLesReferentielsDuSiteEtNommerLesCataloguesManquants() throws Exception {
        // Arrange
        String lieu = lieu("FROID", "Chambre froide");

        // Act
        ResultActions reponse = envoyer(get(PRODUCTION + "/references").param("siteId", site), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.typesRepas[0].id").value(diner))
                .andExpect(jsonPath("$.typesRepas[0].enVigueur").value(true))
                .andExpect(jsonPath("$.lieux[0].id").value(lieu))
                .andExpect(jsonPath("$.lieux[0].nom").value("Chambre froide"))
                .andExpect(jsonPath("$.cataloguesManquants").value(contains("production.categories-perte", "production.causes-perte")));
    }

    @Test
    void doitListerLesMetsActifsEtChercherLesDenrees() throws Exception {
        // Act
        ResultActions mets = envoyer(get(PRODUCTION + "/mets"), lecteur);

        // Assert
        mets.andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[*].nom").value(contains("Pouding", "Poulet à la crème", "Sauté")))
                .andExpect(jsonPath("$.total").value(3));
        envoyer(get(PRODUCTION + "/denrees").param("texte", "poulet"), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(jeu.poulet.toString()))
                .andExpect(jsonPath("$[0].unitePrincipaleId").value(jeu.kg.toString()));
        envoyer(get(PRODUCTION + "/denrees").param("texte", "p"), lecteur).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("texte"));
    }

    @Test
    void doitEnregistrerLaProductionPuisLaRendreDansLaJournee() throws Exception {
        // Arrange
        String corps = "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier + "\", \"typeRepasId\": \"" + diner + "\", \"lignes\": ["
                + "{\"recetteId\": \"" + jeu.pouletCreme + "\", \"planifiee\": 60, \"produite\": 62, \"servie\": 50},"
                + "{\"recetteId\": \"" + jeu.saute + "\", \"planifiee\": 40, \"produite\": 60, \"motifEcart\": \"Équipe de relève\"}]}";

        // Act
        ResultActions reponse = envoyer(put(PRODUCTION + "/productions"), chef, corps);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(PRODUCTION + "/journee").param("siteId", site).param("jour", hier.toString()), lecteur)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seuilEcartPourcentage").value(10))
                .andExpect(jsonPath("$.productions", hasSize(2)))
                .andExpect(jsonPath("$.productions[?(@.nomMets == 'Poulet à la crème')].ecartPourcentage").value(contains(3.3)))
                .andExpect(jsonPath("$.productions[?(@.nomMets == 'Poulet à la crème')].etat").value(contains("SERVI")))
                .andExpect(jsonPath("$.productions[?(@.nomMets == 'Sauté')].motifEcart").value(contains("Équipe de relève")));
    }

    @Test
    void doitRapporterLesChampsInvalidesDUneProduction() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PRODUCTION + "/productions"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier
                + "\", \"typeRepasId\": \"" + diner + "\", \"lignes\": [{\"recetteId\": \"" + jeu.crepes + "\", \"planifiee\": -1}]}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("lignes[0].recetteId", "lignes[0].planifiee")));
    }

    @Test
    void doitRefuserLaSaisieSansLaPermissionEtLaLectureDUnSiteInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PRODUCTION + "/productions"), lecteur, "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(get(PRODUCTION + "/journee").param("siteId", UUID.randomUUID().toString()).param("jour", hier.toString()), lecteur)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("production.site.introuvable"));
    }

    @Test
    void doitInscrireUnSurplusPuisLeLister() throws Exception {
        // Arrange
        String lieu = lieu("FROID", "Chambre froide");

        // Act
        ResultActions creation = envoyer(post(PRODUCTION + "/surplus"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier
                + "\", \"typeRepasId\": \"" + diner + "\", \"recetteId\": \"" + jeu.pouletCreme + "\", \"portions\": 12, \"lieuId\": \""
                + lieu + "\"}");

        // Assert
        creation.andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(PRODUCTION + "/surplus/")));
        envoyer(get(PRODUCTION + "/surplus").param("siteId", site).param("jour", hier.toString()), lecteur)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].nomMets").value("Poulet à la crème"))
                .andExpect(jsonPath("$.elements[0].utiliserAuPlusTard").value(hier.plusDays(2).toString()))
                .andExpect(jsonPath("$.elements[0].nomLieu").value("Chambre froide"))
                .andExpect(jsonPath("$.elements[0].reemploi").value("AUCUN_PROPOSE"));
    }

    @Test
    void doitRapporterLesChampsInvalidesDUnSurplus() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(PRODUCTION + "/surplus"), chef, "{\"siteId\": \"" + site + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("jour", "typeRepasId", "recetteId", "portions", "lieuId")));
    }

    @Test
    void doitInscrireUnePerteValoriseeEtMasquerSaValeurAQuiNeLitPasLesCouts() throws Exception {
        // Arrange
        Classement classement = classement();

        // Act
        ResultActions creation = envoyer(post(PERTES), chef, perteMets(jeu.saute, "3", classement, false));

        // Assert
        creation.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(PERTES + "/")));
        envoyer(get(PERTES).param("siteId", site).param("du", hier.toString()).param("au", hier.toString()), chef)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].objet.nom").value("Sauté"))
                .andExpect(jsonPath("$.elements[0].valeur").value(notNullValue()))
                .andExpect(jsonPath("$.elements[0].valeurPartielle").value(false));
        envoyer(get(PERTES).param("siteId", site).param("du", hier.toString()).param("au", hier.toString()), lecteur)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].quantite").value(3))
                .andExpect(jsonPath("$.elements[0].valeur").value(nullValue()));
    }

    @Test
    void doitInscrireUnePerteDeDenreeDansSonUnite() throws Exception {
        // Arrange
        Classement classement = classement();

        // Act
        ResultActions creation = envoyer(post(PERTES), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier
                + "\", \"objet\": {\"nature\": \"DENREE\", \"id\": \"" + jeu.lait + "\"}, \"quantite\": 1.5, \"categorieId\": \""
                + classement.categorie() + "\", \"causeId\": \"" + classement.cause() + "\", \"commentaire\": \"Périmé\"}");

        // Assert
        creation.andExpect(status().isCreated());
        envoyer(get(PERTES).param("siteId", site).param("du", hier.toString()).param("au", hier.toString()), chef)
                .andExpect(jsonPath("$.elements[0].objet.nature").value("DENREE"))
                .andExpect(jsonPath("$.elements[0].uniteId").value(jeu.litre.toString()))
                .andExpect(jsonPath("$.elements[0].commentaire").value("Périmé"))
                .andExpect(jsonPath("$.elements[0].valeur").value(nullValue()));
    }

    @Test
    void doitDemanderConfirmationDUnePerteQuiDepasseLaProduction() throws Exception {
        // Arrange
        Classement classement = classement();
        envoyer(put(PRODUCTION + "/productions"), chef, "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier + "\", \"typeRepasId\": \""
                + diner + "\", \"lignes\": [{\"recetteId\": \"" + jeu.saute + "\", \"planifiee\": 10, \"produite\": 10}]}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions refus = envoyer(post(PERTES), chef, perteMets(jeu.saute, "11", classement, false));

        // Assert
        refus.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("production.perte.depasse-production"));
        envoyer(post(PERTES), chef, perteMets(jeu.saute, "11", classement, true)).andExpect(status().isCreated());
    }

    @Test
    void doitCorrigerUnePerteUneSeuleFois() throws Exception {
        // Arrange
        Classement classement = classement();
        String perte = idCree(envoyer(post(PERTES), chef, perteMets(jeu.saute, "3", classement, false)));
        String correction = "{\"quantite\": 2, \"categorieId\": \"" + classement.categorie() + "\", \"causeId\": \""
                + classement.cause() + "\", \"motif\": \"Recompte du bac\"}";

        // Act
        ResultActions reponse = envoyer(post(PERTES + "/" + perte + "/corrections"), chef, correction);

        // Assert
        reponse.andExpect(status().isCreated());
        envoyer(post(PERTES + "/" + perte + "/corrections"), chef, correction).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("production.perte.deja-corrigee"));
        envoyer(get(PERTES).param("siteId", site).param("du", hier.toString()).param("au", hier.toString()), chef)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].correction.perteId").value(perte))
                .andExpect(jsonPath("$.elements[0].quantite").value(2));
        envoyer(post(PERTES + "/" + perte + "/corrections"), Jetons.porteur(UUID.randomUUID(), "production.enregistrer"), correction)
                .andExpect(status().isNotFound());
    }

    @Test
    void doitNommerLesFiltresManquantsDuRegistreDesPertes() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PERTES), lecteur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("siteId", "du", "au")));
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLue() throws Exception {
        // Arrange
        envoyer(get(PARAMETRES), lecteur).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.seuilEcartPourcentage").value(10))
                .andExpect(jsonPath("$.dureeConservationSurplusJours").value(2));

        // Act
        ResultActions reponse = remplacerParametres("\"0\"", 15, 3);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        remplacerParametres("\"0\"", 20, 3).andExpect(status().isConflict());
        envoyer(put(PARAMETRES), chef, "{\"seuilEcartPourcentage\": 15, \"dureeConservationSurplusJours\": 3}")
                .andExpect(status().isPreconditionRequired());
        envoyer(get(PARAMETRES), lecteur).andExpect(jsonPath("$.seuilEcartPourcentage").value(15)).andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void doitRapporterLesReglagesInvalidesEtRefuserLeParametrageSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = remplacerParametres("\"0\"", 101, 0);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("seuilEcartPourcentage", "dureeConservationSurplusJours")));
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), lecteur,
                "{\"seuilEcartPourcentage\": 15, \"dureeConservationSurplusJours\": 3}").andExpect(status().isForbidden());
    }

    /** Catégorie et cause de perte désignées. */
    private record Classement(String categorie, String cause) {
    }

    private Classement classement() throws Exception {
        return new Classement(valeurDesignee("production.categories-perte", "RETOURS_CABARETS"),
                valeurDesignee("production.causes-perte", "REFUS_USAGERS"));
    }

    private String perteMets(UUID recette, String portions, Classement classement, boolean confirmer) {
        return "{\"siteId\": \"" + site + "\", \"jour\": \"" + hier + "\", \"typeRepasId\": \"" + diner
                + "\", \"objet\": {\"nature\": \"METS\", \"id\": \"" + recette + "\"}, \"quantite\": " + portions + ", \"categorieId\": \""
                + classement.categorie() + "\", \"causeId\": \"" + classement.cause() + "\", \"confirmerDepassement\": " + confirmer + "}";
    }

    private ResultActions remplacerParametres(String version, int seuil, int duree) throws Exception {
        return envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, version), chef, "{\"seuilEcartPourcentage\": " + seuil
                + ", \"dureeConservationSurplusJours\": " + duree + "}");
    }

    private String lieu(String code, String nom) throws Exception {
        return idCree(envoyer(post("/api/v1/installations/" + site + "/lieux-stockage"), chef, "{\"code\": \"" + code
                + "\", \"nom\": \"" + nom + "\"}"));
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
