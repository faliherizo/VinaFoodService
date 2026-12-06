package ca.vinaitsolution.vinafoodservice.menu.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Menus d'un cycle, règles de composition, validation et coût prévisionnel de bout en bout sur PostgreSQL réel (VF-08) : le bottin et
 * les prix viennent du jeu d'essai du coût de revient, les types de repas et les familles d'un catalogue désigné par le tenant.
 */
class CompositionMenuControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String REGLES = "/api/v1/menu/regles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String SI_CORRESPOND = "If-Match";

    private CoutJeuEssai jeu;
    private String auteur;
    private String validatrice;
    private String configuratrice;
    private String dernierCatalogue;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "referentiel.lire", "referentiel.administrer");
        validatrice = Jetons.porteur(jeu.locataire, "menu.lire", "menu.valider");
        configuratrice = Jetons.porteur(jeu.locataire, "menu.lire", "menu.configurer", "cout.lire");
    }

    @Test
    void doitRendreLaVersionDuCycleEnETag() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\"")).andExpect(jsonPath("$.repas", hasSize(0)));
    }

    @Test
    void doitComposerUnRepasEtRendreLaNouvelleVersion() throws Exception {
        // Arrange
        String cycle = cycle();
        String diner = typesRepas();

        // Act
        ResultActions reponse = composer(cycle, "\"0\"", repas(diner, jeu.saute + "\", \"" + jeu.pouletCreme));

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.repas[0].choix[*].id",
                contains(jeu.saute.toString(), jeu.pouletCreme.toString())));
    }

    @Test
    void doitExigerLaVersionLuePourComposer() throws Exception {
        // Arrange
        String cycle = cycle();
        String diner = typesRepas();

        // Act
        ResultActions reponse = envoyer(put(CYCLES + "/" + cycle + "/repas"), auteur, repas(diner, jeu.saute.toString()));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneVersionPerimee() throws Exception {
        // Arrange
        String cycle = cycle();
        String diner = typesRepas();
        composer(cycle, "\"0\"", repas(diner, jeu.saute.toString())).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = composer(cycle, "\"0\"", repas(diner, jeu.pouletCreme.toString()));

        // Assert
        reponse.andExpect(status().isConflict());
    }

    @Test
    void doitRefuserUnTypeDeRepasHorsDuCatalogueDesigne() throws Exception {
        // Arrange
        String cycle = cycle();
        typesRepas();

        // Act
        ResultActions reponse = composer(cycle, "\"0\"", repas(UUID.randomUUID().toString(), jeu.saute.toString()));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("typeRepasId"));
    }

    @Test
    void doitIgnorerUnChoixAbsentSansErreurServeur() throws Exception {
        // Arrange
        String cycle = cycle();
        String diner = typesRepas();

        // Act
        ResultActions reponse = composer(cycle, "\"0\"", "{\"jour\": 1, \"typeRepasId\": \"" + diner + "\", \"choix\": [\""
                + jeu.saute + "\", null], \"motif\": \"Essai\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.repas[0].choix[*].id", contains(jeu.saute.toString())));
    }

    @Test
    void doitRefuserLaCompositionSansPermissionDEcrire() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = envoyer(put(CYCLES + "/" + cycle + "/repas").header(SI_CORRESPOND, "\"0\""), validatrice,
                repas(UUID.randomUUID().toString(), jeu.saute.toString()));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRendreIntrouvableLeCycleDUnAutreTenant() throws Exception {
        // Arrange
        String cycle = cycle();
        String autre = Jetons.porteur(UUID.randomUUID(), "menu.lire", "menu.ecrire");

        // Act
        ResultActions reponse = envoyer(put(CYCLES + "/" + cycle + "/repas").header(SI_CORRESPOND, "\"0\""), autre,
                repas(UUID.randomUUID().toString(), jeu.saute.toString()));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitSoumettreLeCycleComposePuisLeFaireApprouverParUneAutrePersonne() throws Exception {
        // Arrange
        String cycle = cycleCompose();
        envoyer(post(CYCLES + "/" + cycle + "/soumission").header(SI_CORRESPOND, "\"1\""), auteur).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/approbation").header(SI_CORRESPOND, "\"2\""), validatrice);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.etat").value("APPROUVE"))
                .andExpect(jsonPath("$.validation.decidePar").value(Jetons.sujet("menu.lire", "menu.valider")));
    }

    @Test
    void doitRefuserDeSoumettreUnCycleVide() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/soumission").header(SI_CORRESPOND, "\"0\""), auteur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("menu.cycle.vide"));
    }

    @Test
    void doitRefuserQueLAuteurValideSonPropreCycle() throws Exception {
        // Arrange
        String cycle = cycleCompose();
        String auteurValidateur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "menu.valider");
        envoyer(post(CYCLES + "/" + cycle + "/soumission").header(SI_CORRESPOND, "\"1\""), auteurValidateur)
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/approbation").header(SI_CORRESPOND, "\"2\""), auteurValidateur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("menu.cycle.validation-par-l-auteur"));
    }

    @Test
    void doitRetournerLeCycleAvecLeCommentaireDeLaGestionDeContrats() throws Exception {
        // Arrange
        String cycle = cycleCompose();
        envoyer(post(CYCLES + "/" + cycle + "/soumission").header(SI_CORRESPOND, "\"1\""), auteur).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/retour").header(SI_CORRESPOND, "\"2\""), validatrice,
                "{\"commentaire\": \"Varier le dîner du jour 1.\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.etat").value("RETOURNE"))
                .andExpect(jsonPath("$.validation.commentaire").value("Varier le dîner du jour 1."));
    }

    @Test
    void doitExigerLaPermissionDeValiderPourApprouver() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/approbation").header(SI_CORRESPOND, "\"1\""), auteur);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTracerChaqueModificationDuMenu() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/modifications?page=1&taille=10"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].apres[0]").value(jeu.saute.toString()))
                .andExpect(jsonPath("$.elements[0].auteur").value(Jetons.sujet("menu.lire", "menu.ecrire", "referentiel.lire",
                        "referentiel.administrer")));
    }

    @Test
    void doitControlerLeCycleSelonLesReglesActives() throws Exception {
        // Arrange
        String cycle = cycleCompose();
        regle("{\"strategie\": \"repetition\", \"parametres\": {\"seuil\": 2}, \"severite\": \"BLOQUANTE\", \"estActive\": true}")
                .andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/controles?date=2026-12-04"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estBloquant").value(false))
                .andExpect(jsonPath("$.regles[0].strategie").value("repetition"))
                .andExpect(jsonPath("$.regles[0].statut").value("CONFORME"))
                .andExpect(jsonPath("$.regles[0].facteurs", hasSize(0)));
    }

    @Test
    void doitNommerLesMetsNonClassesDUneRegleDEquilibreDesCouts() throws Exception {
        // Arrange
        String cycle = cycleCompose();
        regle("{\"strategie\": \"equilibre-cout\", \"parametres\": {\"seuil\": 1}, \"severite\": \"AVERTISSEMENT\", "
                + "\"estActive\": true}").andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/controles?date=2026-12-04"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.regles[0].strategie").value("equilibre-cout"))
                .andExpect(jsonPath("$.regles[0].facteurs[0].code").value("nonClasses"))
                .andExpect(jsonPath("$.regles[0].facteurs[1].code").value("metsNonClasse"));
    }

    @Test
    void doitChiffrerLeCoutPrevisionnelDuCycleAuxPrixDuSite() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/cout-previsionnel?date=2026-12-04"), configuratrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cout").value(0.79)).andExpect(jsonPath("$.estPartiel").value(false))
                .andExpect(jsonPath("$.regle").value("parts-egales"));
    }

    @Test
    void doitRefuserLeCoutPrevisionnelSansPermissionDeLireLesCouts() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/cout-previsionnel"), auteur);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitListerLesSeulsMetsActifsDuBottinParTypeDePlat() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/mets?typePlatId=" + jeu.casserole + "&page=1&taille=10"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].nom", contains("Poulet à la crème", "Sauté")));
    }

    @Test
    void doitClasserUnMetsParFamillesEtRendreSaVersion() throws Exception {
        // Arrange
        String poulet = famille();

        // Act
        ResultActions reponse = envoyer(put("/api/v1/menu/mets/" + jeu.saute + "/familles").header(SI_CORRESPOND, "\"0\""),
                configuratrice, "{\"familles\": [\"" + poulet + "\"]}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitExigerLaVersionLuePourClasserUnMets() throws Exception {
        // Act
        ResultActions reponse = envoyer(put("/api/v1/menu/mets/" + jeu.saute + "/familles"), configuratrice, "{\"familles\": []}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitIgnorerUneFamilleAbsenteSansErreurServeur() throws Exception {
        // Arrange
        String poulet = famille();

        // Act
        ResultActions reponse = envoyer(put("/api/v1/menu/mets/" + jeu.saute + "/familles").header(SI_CORRESPOND, "\"0\""),
                configuratrice, "{\"familles\": [null, \"" + poulet + "\"]}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get("/api/v1/menu/mets?page=1&taille=20"), auteur)
                .andExpect(jsonPath("$.elements[?(@.id == '" + jeu.saute + "')].familles[*]", contains(poulet)));
    }

    @Test
    void doitRefuserUneFamilleChoisieDeuxFois() throws Exception {
        // Arrange
        String poulet = famille();

        // Act
        ResultActions reponse = envoyer(put("/api/v1/menu/mets/" + jeu.saute + "/familles").header(SI_CORRESPOND, "\"0\""),
                configuratrice, "{\"familles\": [\"" + poulet + "\", \"" + poulet + "\"]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("familles"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.mets.famille-en-double"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "non-redondance | {\"familles\": [null]} | parametres.familles",
            "harmonie | {\"accords\": [null]} | parametres.accords",
            "couverture-types | {\"typesRepas\": [null]} | parametres.typesRepas",
            "couverture-types | {\"typesPlat\": [null]} | parametres.typesPlat"})
    void doitRefuserUnParametreDeRegleVideApresSesValeursAbsentes(String strategie, String parametres, String champ) throws Exception {
        // Act
        ResultActions reponse = regle("{\"strategie\": \"" + strategie + "\", \"parametres\": " + parametres
                + ", \"severite\": \"AVERTISSEMENT\", \"estActive\": true}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ", hasItem(champ)))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("menu.regle.parametre-requis")));
    }

    @Test
    void doitPublierLesReferencesEtLesStrategiesOffertes() throws Exception {
        // Arrange
        typesRepas();

        // Act
        ResultActions references = envoyer(get("/api/v1/menu/references"), auteur);

        // Assert
        references.andExpect(status().isOk()).andExpect(jsonPath("$.typesRepas[0].code").value("DINER"));
        envoyer(get("/api/v1/menu/strategies"), auteur).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void doitCreerUneRegleEtEnIndiquerLEmplacementEtLaVersion() throws Exception {
        // Act
        ResultActions reponse = regle("{\"strategie\": \"equilibre-cout\", \"parametres\": {\"seuil\": 1}, \"severite\": "
                + "\"AVERTISSEMENT\", \"estActive\": true}");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(REGLES + "/")))
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
    }

    @Test
    void doitModifierUneRegleALaVersionLue() throws Exception {
        // Arrange
        String id = idCree(regle("{\"strategie\": \"equilibre-cout\", \"parametres\": {\"seuil\": 1}, \"severite\": \"BLOQUANTE\", "
                + "\"estActive\": true}"));

        // Act
        ResultActions reponse = envoyer(put(REGLES + "/" + id).header(SI_CORRESPOND, "\"0\""), configuratrice,
                "{\"strategie\": \"equilibre-cout\", \"parametres\": {\"seuil\": 2}, \"severite\": \"BLOQUANTE\", \"estActive\": false}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(REGLES), auteur).andExpect(jsonPath("$[0].parametres.seuil").value(2))
                .andExpect(jsonPath("$[0].estActive").value(false));
    }

    @Test
    void doitRelireLesAccordsProscritsDUneRegleDHarmonie() throws Exception {
        // Arrange
        String poulet = famille();
        String boeuf = idCree(envoyer(post(CATALOGUES + "/" + dernierCatalogue + "/valeurs"), auteur,
                "{\"code\": \"BOEUF\", \"libelles\": {\"fr-CA\": \"BOEUF\"}, \"effetDu\": \"2026-01-01\"}"));
        regle("{\"strategie\": \"harmonie\", \"parametres\": {\"accords\": [{\"premiere\": \"" + poulet + "\", \"seconde\": \"" + boeuf
                + "\"}]}, \"severite\": \"AVERTISSEMENT\", \"estActive\": true}").andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(REGLES), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].parametres.accords[0].premiere").value(poulet))
                .andExpect(jsonPath("$[0].parametres.accords[0].seconde").value(boeuf));
    }

    @Test
    void doitRefuserUneStrategieInconnue() throws Exception {
        // Act
        ResultActions reponse = regle("{\"strategie\": \"au-hasard\", \"parametres\": {}, \"severite\": \"BLOQUANTE\", \"estActive\": true}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("strategie"));
    }

    @Test
    void doitRefuserDeConfigurerLesReglesSansPermission() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(REGLES), auteur, "{\"strategie\": \"repetition\", \"parametres\": {\"seuil\": 2}, "
                + "\"severite\": \"BLOQUANTE\", \"estActive\": true}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String cycle() throws Exception {
        return idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"2026-11-30\"}"));
    }

    /** Cycle dont le dîner du jour 1 offre le sauté : version 1. */
    private String cycleCompose() throws Exception {
        String cycle = cycle();
        composer(cycle, "\"0\"", repas(typesRepas(), jeu.saute.toString())).andExpect(status().isNoContent());
        return cycle;
    }

    /** Désigne le catalogue des types de repas ; rend le dîner. */
    private String typesRepas() throws Exception {
        return valeurDesignee("menu.types-repas", "DINER");
    }

    /** Désigne le catalogue des familles d'aliments ; rend la famille « Poulet ». */
    private String famille() throws Exception {
        return valeurDesignee("menu.familles-aliments", "POULET");
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), auteur, "{\"code\": \"" + role.replace('.', '-') + "\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue d'essai\"}}"));
        dernierCatalogue = catalogue;
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), auteur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), auteur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
        return valeur;
    }

    private static String repas(String typeRepas, String choix) {
        return "{\"jour\": 1, \"typeRepasId\": \"" + typeRepas + "\", \"choix\": [\"" + choix + "\"], \"motif\": \"Essai\"}";
    }

    private ResultActions composer(String cycle, String version, String corps) throws Exception {
        return envoyer(put(CYCLES + "/" + cycle + "/repas").header(SI_CORRESPOND, version), auteur, corps);
    }

    private ResultActions regle(String corps) throws Exception {
        return envoyer(post(REGLES), configuratrice, corps);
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
