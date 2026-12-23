package ca.vinaitsolution.vinafoodservice.incident.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-12 a de bout en bout sur PostgreSQL réel, par la vraie source (ADR 0196) : des exports réels, consignés au journal des accès,
 * dépassent la règle du tenant → événement ouvert avec ses facteurs, rubriques préremplies et signalement préparé ; rubriques
 * complétées puis clôture ; règles versionnées (If-Match) ; isolation. Un essai par comportement.
 */
class IncidentControllerTest extends IntegrationPostgres {

    private static final String EVENEMENTS = "/api/v1/securite/evenements";
    private static final String SEUILS = "/api/v1/securite/seuils";
    private static final String EXPORT_JOURNAL = "/api/v1/audit/configuration/exports";
    private static final String EXPORTATEUR = "audit.configuration.exporter";
    private static final String DEUX_EXPORTS = "{\"echecsAuthentification\": {\"seuil\": 10, \"fenetreMinutes\": 15}, "
            + "\"exports\": {\"seuil\": 2, \"fenetreMinutes\": 60}}";
    private static final String REGLES = "{\"echecsAuthentification\": {\"seuil\": 5, \"fenetreMinutes\": 30}, "
            + "\"exports\": {\"seuil\": 8, \"fenetreMinutes\": 120}}";
    private static final String RUBRIQUES = "{\"renseignementsVises\": \"Journal de configuration\", \"circonstances\": "
            + "\"Exports répétés\", \"periodeDebut\": \"2026-11-12T20:00:00Z\", \"periodeFin\": \"2026-11-12T21:00:00Z\", "
            + "\"priseConnaissance\": \"2026-11-12T21:00:00Z\", \"personnesConcernees\": 0, \"personnesAuQuebec\": 0, "
            + "\"mesures\": \"Accès revu\"}";
    private static final String CLOTURE = "{\"causes\": \"Script d'archivage\", \"actions\": \"Accès revu\", "
            + "\"mesuresPreventives\": \"Export planifié\"}";
    private final UUID locataire = UUID.randomUUID();
    private final String responsable = Jetons.porteur(locataire, "securite.evenements.gerer", "notification.administrer");
    private final String lecteurDeRecettes = Jetons.porteur(locataire, "recette.lire");

    @Autowired
    private Clock horloge;

    @Test
    void doitOuvrirUnEvenementExpliqueQuandDesExportsReelsDepassentLaRegleDuTenant() throws Exception {
        // Arrange
        regler(DEUX_EXPORTS);

        // Act
        exporterLeJournal(3);

        // Assert
        attendreEvenements(1).andExpect(jsonPath("$.elements[0].statut").value("OUVERT"))
                .andExpect(jsonPath("$.elements[0].nature").value("EXPORTS_MASSIFS"))
                .andExpect(jsonPath("$.elements[0].acteurEnCause").value(Jetons.sujet(EXPORTATEUR)))
                .andExpect(jsonPath("$.elements[0].facteurs.nombre").value(3))
                .andExpect(jsonPath("$.elements[0].facteurs.seuil").value(2))
                .andExpect(jsonPath("$.elements[0].facteurs.fenetreMinutes").value(60))
                .andExpect(jsonPath("$.elements[0].rubriques.personnesConcernees").value(0));
    }

    @Test
    void doitNotifierLesDestinatairesDeLEvenementOuvert() throws Exception {
        // Arrange
        regler(DEUX_EXPORTS);
        envoyer(post("/api/v1/notifications/destinataires"), "{\"destinataires\": {\"EVENEMENT_SECURITE\": [\"rssi@exemple.ca\"]}}")
                .andExpect(status().isNoContent());

        // Act
        exporterLeJournal(3);

        // Assert
        attendreEvenements(1);
        lire("/api/v1/notifications").andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].type").value("EVENEMENT_SECURITE"));
    }

    @Test
    void doitCompleterLesRubriquesDUnEvenementOuvert() throws Exception {
        // Arrange
        String id = evenementOuvert();

        // Act
        ResultActions rubriques = envoyer(post(EVENEMENTS + "/" + id + "/rubriques"), RUBRIQUES);

        // Assert
        rubriques.andExpect(status().isNoContent());
        lire(EVENEMENTS + "/" + id).andExpect(jsonPath("$.statut").value("OUVERT")).andExpect(jsonPath("$.rubriques.mesures").value("Accès revu"));
    }

    @Test
    void doitRefuserParChampUneClotureSansCauses() throws Exception {
        // Arrange
        String id = evenementOuvert();
        envoyer(post(EVENEMENTS + "/" + id + "/rubriques"), RUBRIQUES).andExpect(status().isNoContent());

        // Act
        ResultActions cloture = envoyer(post(EVENEMENTS + "/" + id + "/cloture"), "{\"causes\": \"\"}");

        // Assert
        cloture.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("causes"));
    }

    @Test
    void doitCloreLEvenementEnConservantSesFacteurs() throws Exception {
        // Arrange
        String id = evenementOuvert();
        envoyer(post(EVENEMENTS + "/" + id + "/rubriques"), RUBRIQUES).andExpect(status().isNoContent());

        // Act
        ResultActions cloture = envoyer(post(EVENEMENTS + "/" + id + "/cloture"), CLOTURE);

        // Assert
        cloture.andExpect(status().isNoContent());
        lire(EVENEMENTS + "/" + id).andExpect(jsonPath("$.statut").value("CLOS")).andExpect(jsonPath("$.facteurs.nombre").value(3));
    }

    @Test
    void doitRefuserDeCloreUnEvenementDejaClos() throws Exception {
        // Arrange
        String id = evenementOuvert();
        envoyer(post(EVENEMENTS + "/" + id + "/rubriques"), RUBRIQUES).andExpect(status().isNoContent());
        envoyer(post(EVENEMENTS + "/" + id + "/cloture"), CLOTURE).andExpect(status().isNoContent());

        // Act
        ResultActions cloture = envoyer(post(EVENEMENTS + "/" + id + "/cloture"), "{\"causes\": \"a\", \"actions\": \"b\", \"mesuresPreventives\": \"c\"}");

        // Assert
        cloture.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("incident.evenement-clos"));
    }

    @Test
    void doitLireLesReglesDeLaPlateformeTantQueLeTenantNEnAPasDefini() throws Exception {
        // Act
        ResultActions seuils = lire(SEUILS);

        // Assert
        seuils.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.echecsAuthentification.seuil").value(10)).andExpect(jsonPath("$.echecsAuthentification.fenetreMinutes").value(15))
                .andExpect(jsonPath("$.exports.seuil").value(20)).andExpect(jsonPath("$.exports.fenetreMinutes").value(60))
                .andExpect(jsonPath("$.bornes.seuilMaximum").value(1000)).andExpect(jsonPath("$.bornes.fenetreMaximaleMinutes").value(1440))
                .andExpect(jsonPath("$.version").value(0)).andExpect(jsonPath("$.estParDefaut").value(true));
    }

    @Test
    void doitExigerLaVersionLuePourRemplacerLesRegles() throws Exception {
        // Act
        ResultActions remplacement = envoyer(put(SEUILS), REGLES);

        // Assert
        remplacement.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRemplacerLesReglesSurLaVersionLue() throws Exception {
        // Act
        ResultActions remplacement = envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), REGLES);

        // Assert
        remplacement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(SEUILS).andExpect(header().string(HttpHeaders.ETAG, "\"1\"")).andExpect(jsonPath("$.exports.seuil").value(8))
                .andExpect(jsonPath("$.estParDefaut").value(false));
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionPerimee() throws Exception {
        // Arrange
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), REGLES).andExpect(status().isNoContent());

        // Act
        ResultActions remplacement = envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), REGLES);

        // Assert
        remplacement.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @Test
    void doitRefuserParChampDesReglesHorsBornes() throws Exception {
        // Act
        ResultActions refus = envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"echecsAuthentification\": {\"seuil\": 0, \"fenetreMinutes\": 15}, \"exports\": {\"seuil\": 5, \"fenetreMinutes\": 2000}}");

        // Assert
        refus.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("echecsAuthentification.seuil"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("exports.fenetreMinutes"));
    }

    @Test
    void doitRefuserParChampUneRegleManquante() throws Exception {
        // Act
        ResultActions refus = envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"echecsAuthentification\": {\"seuil\": 5, \"fenetreMinutes\": 15}}");

        // Assert
        refus.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("exports.seuil"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("exports.fenetreMinutes"));
    }

    @Test
    void doitRendre404PourUnEvenementInconnu() throws Exception {
        // Act
        ResultActions lecture = lire(EVENEMENTS + "/" + UUID.randomUUID());

        // Assert
        lecture.andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLesReglesDUnTenantDeCellesDUnAutre() throws Exception {
        // Arrange
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), REGLES).andExpect(status().isNoContent());
        UUID autre = UUID.randomUUID();
        Jetons.inscrire(autre);

        // Act
        ResultActions seuils = mvc.perform(get(SEUILS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(autre, "securite.evenements.gerer")));

        // Assert
        seuils.andExpect(jsonPath("$.estParDefaut").value(true)).andExpect(jsonPath("$.exports.seuil").value(20));
    }

    @Test
    void doitRefuserLaLectureDesReglesSansLaPermission() throws Exception {
        // Act
        ResultActions lecture = mvc.perform(get(SEUILS).header(HttpHeaders.AUTHORIZATION, lecteurDeRecettes));

        // Assert
        lecture.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLeRemplacementDesReglesSansLaPermission() throws Exception {
        // Act
        ResultActions remplacement = mvc.perform(put(SEUILS).header(HttpHeaders.AUTHORIZATION, lecteurDeRecettes)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        remplacement.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLeRegistreDesEvenementsSansLaPermission() throws Exception {
        // Act
        ResultActions lecture = mvc.perform(get(EVENEMENTS).header(HttpHeaders.AUTHORIZATION, lecteurDeRecettes));

        // Assert
        lecture.andExpect(status().isForbidden());
    }

    /** Règle de deux exports par heure, trois exports réels, et l'identifiant de l'événement ouvert. */
    private String evenementOuvert() throws Exception {
        regler(DEUX_EXPORTS);
        exporterLeJournal(3);
        return JsonPath.read(attendreEvenements(1).andReturn().getResponse().getContentAsString(), "$.elements[0].id");
    }

    private void regler(String corps) throws Exception {
        String version = lire(SEUILS).andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, version), corps).andExpect(status().isNoContent());
    }

    private void exporterLeJournal(int fois) throws Exception {
        for (int rang = 0; rang < fois; rang++) {
            exporterUneFois();
        }
    }

    private void exporterUneFois() throws Exception {
        mvc.perform(post(EXPORT_JOURNAL).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, EXPORTATEUR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"debut\": \"" + LocalDate.now(horloge).minusDays(1) + "\", \"fin\": \""
                        + LocalDate.now(horloge) + "\", \"format\": \"csv\"}")).andExpect(status().isOk());
    }

    private ResultActions attendreEvenements(int total) throws Exception {
        await().atMost(Duration.ofSeconds(10)).until(() -> JsonPath.<Integer>read(lire(EVENEMENTS).andReturn().getResponse()
                .getContentAsString(), "$.total") == total);
        return lire(EVENEMENTS).andExpect(jsonPath("$.total").value(total));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, responsable));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, responsable).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
