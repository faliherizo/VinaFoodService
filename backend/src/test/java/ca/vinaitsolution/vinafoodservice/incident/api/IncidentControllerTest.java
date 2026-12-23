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
 * dépassent la règle du tenant → événement ouvert avec ses facteurs, rubriques préremplies et signalement préparé ; un seul par fenêtre ;
 * rubriques complétées puis clôture ; règles versionnées (If-Match) ; isolation.
 */
class IncidentControllerTest extends IntegrationPostgres {

    private static final String EVENEMENTS = "/api/v1/securite/evenements";
    private static final String SEUILS = "/api/v1/securite/seuils";
    private static final String EXPORT_JOURNAL = "/api/v1/audit/configuration/exports";
    private static final String EXPORTATEUR = "audit.configuration.exporter";
    private final UUID locataire = UUID.randomUUID();
    private final String responsable = Jetons.porteur(locataire, "securite.evenements.gerer", "notification.administrer");

    @Autowired
    private Clock horloge;

    @Test
    void doitSignalerDesExportsMassifsReelsPuisSuivreLEvenementJusquASaCloture() throws Exception {
        // Arrange
        regler("{\"echecsAuthentification\": {\"seuil\": 10, \"fenetreMinutes\": 15}, \"exports\": {\"seuil\": 2, \"fenetreMinutes\": 60}}");
        envoyer(post("/api/v1/notifications/destinataires"), "{\"destinataires\": {\"EVENEMENT_SECURITE\": [\"rssi@exemple.ca\"]}}")
                .andExpect(status().isNoContent());

        // Act
        exporterLeJournal(3);

        // Assert
        String registre = attendreEvenements(1).andExpect(jsonPath("$.elements[0].statut").value("OUVERT"))
                .andExpect(jsonPath("$.elements[0].nature").value("EXPORTS_MASSIFS"))
                .andExpect(jsonPath("$.elements[0].acteurEnCause").value(Jetons.sujet(EXPORTATEUR)))
                .andExpect(jsonPath("$.elements[0].facteurs.nombre").value(3))
                .andExpect(jsonPath("$.elements[0].facteurs.seuil").value(2))
                .andExpect(jsonPath("$.elements[0].facteurs.fenetreMinutes").value(60))
                .andExpect(jsonPath("$.elements[0].rubriques.personnesConcernees").value(0)).andReturn().getResponse().getContentAsString();
        lire("/api/v1/notifications").andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].type").value("EVENEMENT_SECURITE"));
        String id = JsonPath.read(registre, "$.elements[0].id");
        envoyer(post(EVENEMENTS + "/" + id + "/rubriques"), "{\"renseignementsVises\": \"Journal de configuration\", \"circonstances\": "
                + "\"Exports répétés\", \"periodeDebut\": \"2026-11-12T20:00:00Z\", \"periodeFin\": \"2026-11-12T21:00:00Z\", "
                + "\"priseConnaissance\": \"2026-11-12T21:00:00Z\", \"personnesConcernees\": 0, \"personnesAuQuebec\": 0, "
                + "\"mesures\": \"Accès revu\"}").andExpect(status().isNoContent());
        envoyer(post(EVENEMENTS + "/" + id + "/cloture"), "{\"causes\": \"\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("causes"));
        envoyer(post(EVENEMENTS + "/" + id + "/cloture"), "{\"causes\": \"Script d'archivage\", \"actions\": \"Accès revu\", "
                + "\"mesuresPreventives\": \"Export planifié\"}").andExpect(status().isNoContent());
        lire(EVENEMENTS + "/" + id).andExpect(jsonPath("$.statut").value("CLOS")).andExpect(jsonPath("$.rubriques.mesures").value("Accès revu"))
                .andExpect(jsonPath("$.facteurs.nombre").value(3));
        envoyer(post(EVENEMENTS + "/" + id + "/cloture"), "{\"causes\": \"a\", \"actions\": \"b\", \"mesuresPreventives\": \"c\"}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("incident.evenement-clos"));
    }

    @Test
    void doitLireLesReglesDeLaPlateformePuisLesRemplacerSurLaVersionLue() throws Exception {
        // Act
        ResultActions seuils = lire(SEUILS);

        // Assert
        seuils.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.echecsAuthentification.seuil").value(10)).andExpect(jsonPath("$.echecsAuthentification.fenetreMinutes").value(15))
                .andExpect(jsonPath("$.exports.seuil").value(20)).andExpect(jsonPath("$.exports.fenetreMinutes").value(60))
                .andExpect(jsonPath("$.bornes.seuilMaximum").value(1000)).andExpect(jsonPath("$.bornes.fenetreMaximaleMinutes").value(1440))
                .andExpect(jsonPath("$.version").value(0)).andExpect(jsonPath("$.estParDefaut").value(true));
        String corps = "{\"echecsAuthentification\": {\"seuil\": 5, \"fenetreMinutes\": 30}, \"exports\": {\"seuil\": 8, \"fenetreMinutes\": 120}}";
        envoyer(put(SEUILS), corps).andExpect(status().isPreconditionRequired());
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), corps).andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), corps).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
        lire(SEUILS).andExpect(header().string(HttpHeaders.ETAG, "\"1\"")).andExpect(jsonPath("$.exports.seuil").value(8))
                .andExpect(jsonPath("$.estParDefaut").value(false));
    }

    @Test
    void doitRefuserParChampDesReglesHorsBornesEtIsolerLesTenants() throws Exception {
        // Act
        ResultActions refus = envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"echecsAuthentification\": {\"seuil\": 0, \"fenetreMinutes\": 15}, \"exports\": {\"seuil\": 5, \"fenetreMinutes\": 2000}}");

        // Assert
        refus.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("echecsAuthentification.seuil"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("exports.fenetreMinutes"));
        envoyer(put(SEUILS).header(HttpHeaders.IF_MATCH, "\"0\""), "{\"echecsAuthentification\": {\"seuil\": 5, \"fenetreMinutes\": 15}}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("exports.seuil"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("exports.fenetreMinutes"));
        mvc.perform(get(EVENEMENTS + "/" + UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, responsable)).andExpect(status().isNotFound());
        UUID autre = UUID.randomUUID();
        Jetons.inscrire(autre);
        mvc.perform(get(SEUILS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(autre, "securite.evenements.gerer")))
                .andExpect(jsonPath("$.estParDefaut").value(true));
        mvc.perform(get(SEUILS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "recette.lire"))).andExpect(status().isForbidden());
        mvc.perform(put(SEUILS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "recette.lire")).header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mvc.perform(get(EVENEMENTS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "recette.lire"))).andExpect(status().isForbidden());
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
