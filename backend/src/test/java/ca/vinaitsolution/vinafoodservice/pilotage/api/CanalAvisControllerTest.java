package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.api.ScenarioSurveillance;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Canal courriel des avis d'alertes de bout en bout sur PostgreSQL réel (VF-59, ADR 0186) : adresse nominative du compte local,
 * consentement explicite, retrait, plafond du tenant, et résumé préparé dans la boîte d'envoi après l'émission.
 */
class CanalAvisControllerTest extends IntegrationPostgres {

    private static final String ALERTES = "/api/v1/pilotage/alertes";
    private static final String CANAL = ALERTES + "/avis/canal";
    private static final String PLAFOND = ALERTES + "/avis/plafond-courriels";
    private static final String[] LECTURES = {"inventaire.lire", "production.lire", "pilotage.lire"};
    private static final String ADRESSE = "chef-camp@exemple-fictif.example";

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private EmettreAvisAlertesGestionnaire emission;
    @Autowired
    private Horloge horloge;
    private ScenarioSurveillance scenario;
    private LocalDate aujourdhui;
    private Instant le;
    private String lecteur;
    private String configurateur;

    @BeforeEach
    void monterLeTenant() throws Exception {
        le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioSurveillance(mvc, entrees).monter(le);
        lecteur = Jetons.porteur(scenario.locataire(), LECTURES);
        configurateur = Jetons.porteur(scenario.locataire(), "pilotage.alertes.configurer");
    }

    @Test
    void doitDireQuUnCompteSansAdresseNePeutRecevoirDeCourriel() throws Exception {
        // Act
        ResultActions lu = lire(CANAL, lecteur);

        // Assert
        lu.andExpect(status().isOk()).andExpect(jsonPath("$.adresse").value(nullValue())).andExpect(jsonPath("$.courriel").value(false))
                .andExpect(jsonPath("$.langue").value("fr-CA")).andExpect(jsonPath("$.plafondQuotidien").value(4));
        choisir(lecteur, "{\"courriel\": true, \"consentement\": true}").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("pilotage.avis.courriel.adresse-inconnue"));
    }

    @Test
    void doitConsentirPuisRetirerAvecLAdresseDuCompteLocal() throws Exception {
        // Arrange
        compteLocal(LECTURES);

        // Act
        ResultActions consenti = choisir(lecteur, "{\"courriel\": true, \"consentement\": true, \"langue\": \"en-CA\"}");

        // Assert
        consenti.andExpect(status().isNoContent());
        lire(CANAL, lecteur).andExpect(jsonPath("$.adresse").value(ADRESSE)).andExpect(jsonPath("$.courriel").value(true))
                .andExpect(jsonPath("$.langue").value("en-CA")).andExpect(jsonPath("$.consentiLe").isNotEmpty());
        choisir(lecteur, "{\"courriel\": false}").andExpect(status().isNoContent());
        lire(CANAL, lecteur).andExpect(jsonPath("$.courriel").value(false)).andExpect(jsonPath("$.consentiLe").value(nullValue()))
                .andExpect(jsonPath("$.retireLe").isNotEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("choixIncomplets")
    void doitRefuserParChampUnChoixIncomplet(String corps, String champ, String code) throws Exception {
        // Arrange
        compteLocal(LECTURES);

        // Act
        ResultActions reponse = choisir(lecteur, corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    static Stream<Arguments> choixIncomplets() {
        return Stream.of(
                Arguments.of("{}", "courriel", "pilotage.avis.courriel.choix-requis"),
                Arguments.of("{\"courriel\": true}", "consentement", "pilotage.avis.courriel.consentement-requis"),
                Arguments.of("{\"courriel\": true, \"consentement\": true, \"langue\": \"es-MX\"}", "langue",
                        "pilotage.avis.courriel.langue-inconnue"));
    }

    @Test
    void doitPreparerUnSeulResumeDansMaLangueApresLEmission() throws Exception {
        // Arrange
        compteLocal(LECTURES);
        scenario.lot("3", aujourdhui.minusDays(1), le);
        scenario.lot("4", aujourdhui.minusDays(2), le);
        abonnerALaDateLimite();
        choisir(lecteur, "{\"courriel\": true, \"consentement\": true, \"langue\": \"en-CA\"}").andExpect(status().isNoContent());

        // Act
        int avis = emettre();

        // Assert
        assertThat(avis).isEqualTo(2);
        assertThat(notifications()).containsExactly(Map.of("type", "AVIS_ALERTES", "destinataire", ADRESSE, "langue", "en-CA"));
        emettre();
        assertThat(notifications()).hasSize(1);
    }

    @Test
    void doitNePreparerAucunCourrielSansConsentement() throws Exception {
        // Arrange
        compteLocal(LECTURES);
        scenario.lot("3", aujourdhui.minusDays(1), le);
        abonnerALaDateLimite();

        // Act
        int avis = emettre();

        // Assert
        assertThat(avis).isEqualTo(1);
        assertThat(notifications()).isEmpty();
    }

    @Test
    void doitFixerLePlafondEtLeConsignerAuJournal() throws Exception {
        // Act
        ResultActions fixe = mvc.perform(put(PLAFOND).header(HttpHeaders.AUTHORIZATION, configurateur)
                .contentType("application/json").content("{\"plafondQuotidien\": 2}"));

        // Assert
        fixe.andExpect(status().isNoContent());
        lire(PLAFOND, configurateur).andExpect(jsonPath("$.plafondQuotidien").value(2)).andExpect(jsonPath("$.minimum").value(1))
                .andExpect(jsonPath("$.maximum").value(24));
        lire(CANAL, lecteur).andExpect(jsonPath("$.plafondQuotidien").value(2));
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = :l "
                + "AND domaine = 'pilotage.alertes.courriels'").param("l", scenario.locataire()).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnPlafondHorsBornes() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(PLAFOND).header(HttpHeaders.AUTHORIZATION, configurateur).contentType("application/json")
                .content("{\"plafondQuotidien\": 25}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ", contains("plafondQuotidien")));
    }

    @Test
    void doitRefuserParChampUnPlafondSansCorps() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(PLAFOND).header(HttpHeaders.AUTHORIZATION, configurateur));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ", contains("plafondQuotidien")));
    }

    @Test
    void doitRefuserLaLectureDuPlafondSansPermission() throws Exception {
        // Act
        ResultActions reponse = lire(PLAFOND, lecteur);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLePlafondAUneConfigurationLimiteeAUnSite() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(scenario.locataire(), UUID.fromString(scenario.site()), "pilotage.alertes.configurer");

        // Act
        ResultActions reponse = mvc.perform(put(PLAFOND).header(HttpHeaders.AUTHORIZATION, limite).contentType("application/json")
                .content("{\"plafondQuotidien\": 3}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitIsolerLeCanalDUnAutreTenant() throws Exception {
        // Arrange
        compteLocal(LECTURES);
        choisir(lecteur, "{\"courriel\": true, \"consentement\": true}").andExpect(status().isNoContent());
        String ailleurs = Jetons.porteur(UUID.randomUUID(), LECTURES);

        // Act
        ResultActions lu = lire(CANAL, ailleurs);

        // Assert
        lu.andExpect(status().isOk()).andExpect(jsonPath("$.courriel").value(false)).andExpect(jsonPath("$.adresse").value(nullValue()));
    }

    /** Compte local du sujet de ces permissions, avec l'adresse nominative de l'essai. */
    private void compteLocal(String... permissions) {
        proprietaire().sql("""
                INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel)
                SELECT locataire_id, id, :c FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s
                """).param("c", ADRESSE).param("l", scenario.locataire()).param("s", Jetons.sujet(permissions)).update();
    }

    private void abonnerALaDateLimite() throws Exception {
        scenario.envoyer(put(ALERTES + "/abonnements/moi"), lecteur, "{\"cibles\": [{\"type\": \"DATE_LIMITE\"}]}")
                .andExpect(status().isNoContent());
    }

    private List<Map<String, Object>> notifications() {
        return proprietaire().sql("SELECT type, destinataire, langue FROM notification.notification WHERE locataire_id = :l")
                .param("l", scenario.locataire()).query().listOfRows();
    }

    private int emettre() {
        return emission.traiter(new EmettreAvisAlertesCommande(new LocataireId(scenario.locataire())));
    }

    private ResultActions choisir(String jeton, String corps) throws Exception {
        return scenario.envoyer(put(CANAL), jeton, corps);
    }

    private ResultActions lire(String route, String jeton) throws Exception {
        return mvc.perform(get(route).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
