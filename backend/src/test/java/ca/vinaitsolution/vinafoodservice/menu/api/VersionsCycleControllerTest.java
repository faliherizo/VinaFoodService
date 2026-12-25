package ca.vinaitsolution.vinafoodservice.menu.api;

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

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Nouvelle version d'un cycle approuvé, retour commenté par cellule, motif exigé hors recommandation, noms lisibles, règles figées à
 * l'approbation et portée d'une règle, de bout en bout sur PostgreSQL réel (VF-90, ADR 0205).
 */
class VersionsCycleControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String REGLES = "/api/v1/menu/regles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String SI_CORRESPOND = "If-Match";

    private CoutJeuEssai jeu;
    private String auteur;
    private String validatrice;
    private String configuratrice;
    private String diner;

    @BeforeEach
    void preparerLeTenant() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "referentiel.lire", "referentiel.administrer");
        validatrice = Jetons.porteur(jeu.locataire, "menu.lire", "menu.valider");
        configuratrice = Jetons.porteur(jeu.locataire, "menu.lire", "menu.configurer");
        diner = valeurDesignee("menu.types-repas", "DINER");
    }

    @Test
    void doitCreerUneNouvelleVersionEnBrouillonLieeALaPrecedente() throws Exception {
        // Arrange
        String cycle = cycleApprouve();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), auteur);

        // Assert
        String nouvelle = idCree(reponse.andExpect(header().string(HttpHeaders.LOCATION, startsWith(CYCLES + "/"))));
        envoyer(get(CYCLES + "/" + nouvelle), auteur).andExpect(jsonPath("$.etat").value("BROUILLON"))
                .andExpect(jsonPath("$.lignee.numero").value(2)).andExpect(jsonPath("$.lignee.precedenteId").value(cycle))
                .andExpect(jsonPath("$.lignee.creeeParNom").value("Utilisateur de test"))
                .andExpect(jsonPath("$.repas[0].choix[0].id").value(jeu.saute.toString()));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.etat").value("APPROUVE"))
                .andExpect(jsonPath("$.lignee.suivanteId").value(nouvelle));
    }

    @Test
    void doitNeCreerQuUneNouvelleVersionSousDeuxDemandesSimultanees() throws Exception {
        // Arrange
        String cycle = cycleApprouve();

        // Act
        List<Integer> statuts = deuxPostsSimultanes(CYCLES + "/" + cycle + "/nouvelle-version");

        // Assert
        assertThat(statuts).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void doitRefuserUneSecondeNouvelleVersion() throws Exception {
        // Arrange
        String cycle = cycleApprouve();
        envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), auteur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), auteur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("menu.cycle.nouvelle-version-existante"));
    }

    @Test
    void doitRefuserUneNouvelleVersionDUnBrouillon() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), auteur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("menu.cycle.transition-invalide"));
    }

    @Test
    void doitExigerLaPermissionDEcrirePourUneNouvelleVersion() throws Exception {
        // Arrange
        String cycle = cycleApprouve();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), validatrice);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRendreIntrouvableLaNouvelleVersionDUnCycleDUnAutreTenant() throws Exception {
        // Arrange
        String cycle = cycleApprouve();
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "menu.lire", "menu.ecrire");

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), autreTenant);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRemplacerLaVersionPrecedenteALApprobationDeLaNouvelle() throws Exception {
        // Arrange
        String cycle = cycleApprouve();
        String nouvelle = idCree(envoyer(post(CYCLES + "/" + cycle + "/nouvelle-version"), auteur));
        envoyer(post(CYCLES + "/" + nouvelle + "/soumission").header(SI_CORRESPOND, "\"0\""), auteur).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + nouvelle + "/approbation").header(SI_CORRESPOND, "\"1\""), validatrice);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.etat").value("REMPLACE"));
    }

    @Test
    void doitRetournerAvecDesCommentairesParCelluleEtNommerLesPersonnes() throws Exception {
        // Arrange
        String cycle = cycleSoumis();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/retour").header(SI_CORRESPOND, "\"2\""), validatrice,
                "{\"commentaires\": [{\"jour\": 1, \"typeRepasId\": \"" + diner + "\", \"commentaire\": \"Trop de friture\"}]}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.etat").value("RETOURNE"))
                .andExpect(jsonPath("$.validation.commentaire").doesNotExist())
                .andExpect(jsonPath("$.validation.commentaires[0].jour").value(1))
                .andExpect(jsonPath("$.validation.commentaires[0].typeRepasId").value(diner))
                .andExpect(jsonPath("$.validation.commentaires[0].commentaire").value("Trop de friture"))
                .andExpect(jsonPath("$.validation.soumisParNom").value("Utilisateur de test"))
                .andExpect(jsonPath("$.validation.decideParNom").value("Utilisateur de test"));
    }

    @Test
    void doitRefuserUnCommentaireDeCelluleHorsDuCycle() throws Exception {
        // Arrange
        String cycle = cycleSoumis();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/retour").header(SI_CORRESPOND, "\"2\""), validatrice,
                "{\"commentaires\": [{\"jour\": 8, \"typeRepasId\": \"" + UUID.randomUUID() + "\", \"commentaire\": \"Hors cycle\"}]}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("commentaires[0].jour")))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("menu.retour.type-repas-inconnu")));
    }

    @Test
    void doitEcarterUneCelluleNulleEtExigerAlorsLeCommentaireGeneral() throws Exception {
        // Arrange
        String cycle = cycleSoumis();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/retour").header(SI_CORRESPOND, "\"2\""), validatrice,
                "{\"commentaires\": [null]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("commentaire"));
    }

    @Test
    void doitExigerUnCommentaireAuRetour() throws Exception {
        // Arrange
        String cycle = cycleSoumis();

        // Act
        ResultActions reponse = envoyer(post(CYCLES + "/" + cycle + "/retour").header(SI_CORRESPOND, "\"2\""), validatrice, "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("commentaire"));
    }

    @Test
    void doitFigerLesReglesALApprobationEtLesIndiquerAuxControles() throws Exception {
        // Arrange
        regle("{\"strategie\": \"repetition\", \"parametres\": {\"seuil\": 2}, \"severite\": \"AVERTISSEMENT\", \"estActive\": true}")
                .andExpect(status().isCreated());
        String cycle = cycleApprouve();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/controles?date=2026-12-04"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.reglesFigeesLe").value(notNullValue()));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.reglesFigeesLe").value(notNullValue()));
    }

    @Test
    void doitControlerUnBrouillonSelonLesReglesActives() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/controles?date=2026-12-04"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.reglesFigeesLe").doesNotExist());
    }

    @Test
    void doitRefuserUnePorteeDeRegleHorsDesTypesDeSiteDuTenant() throws Exception {
        // Act
        ResultActions reponse = regle("{\"strategie\": \"repetition\", \"parametres\": {\"seuil\": 2}, \"severite\": \"BLOQUANTE\", "
                + "\"estActive\": true, \"typeSiteId\": \"" + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("typeSiteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.regle.reference-inconnue"));
    }

    @Test
    void doitRelireUneRegleSansPorteeEtPublierLesTypesDeSite() throws Exception {
        // Arrange
        regle("{\"strategie\": \"repetition\", \"parametres\": {\"seuil\": 2}, \"severite\": \"BLOQUANTE\", \"estActive\": true}")
                .andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(REGLES), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].typeSiteId").doesNotExist());
        envoyer(get("/api/v1/menu/references"), auteur).andExpect(status().isOk()).andExpect(jsonPath("$.typesSite").isArray());
    }

    @Test
    void doitNommerLAuteurDeChaqueModificationDeLHistorique() throws Exception {
        // Arrange
        String cycle = cycleCompose();

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/modifications?page=1&taille=10"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].auteurNom").value("Utilisateur de test"))
                .andExpect(jsonPath("$.elements[0].recommandesEcartes").isEmpty());
    }

    private String cycle() throws Exception {
        return idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"2026-11-30\"}"));
    }

    /** Cycle dont le dîner du jour 1 offre le sauté : version 1. */
    private String cycleCompose() throws Exception {
        String cycle = cycle();
        envoyer(put(CYCLES + "/" + cycle + "/repas").header(SI_CORRESPOND, "\"0\""), auteur, "{\"jour\": 1, \"typeRepasId\": \"" + diner
                + "\", \"choix\": [\"" + jeu.saute + "\"], \"motif\": \"Essai\"}").andExpect(status().isNoContent());
        return cycle;
    }

    /** Cycle composé puis soumis : version 2. */
    private String cycleSoumis() throws Exception {
        String cycle = cycleCompose();
        envoyer(post(CYCLES + "/" + cycle + "/soumission").header(SI_CORRESPOND, "\"1\""), auteur).andExpect(status().isNoContent());
        return cycle;
    }

    /** Cycle soumis puis approuvé par une autre personne : version 3. */
    private String cycleApprouve() throws Exception {
        String cycle = cycleSoumis();
        envoyer(post(CYCLES + "/" + cycle + "/approbation").header(SI_CORRESPOND, "\"2\""), validatrice).andExpect(status().isNoContent());
        return cycle;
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

    private ResultActions regle(String corps) throws Exception {
        return envoyer(post(REGLES), configuratrice, corps);
    }

    /** Statuts de deux POST de l'auteur sur le même chemin, lâchés ensemble sur deux fils. */
    private List<Integer> deuxPostsSimultanes(String chemin) throws Exception {
        CountDownLatch depart = new CountDownLatch(1);
        Callable<Integer> demande = () -> {
            depart.await();
            return envoyer(post(chemin), auteur).andReturn().getResponse().getStatus();
        };
        try (ExecutorService fils = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> reponses = List.of(fils.submit(demande), fils.submit(demande));
            depart.countDown();
            return List.of(reponses.get(0).get(), reponses.get(1).get());
        }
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
