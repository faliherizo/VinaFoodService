package ca.vinaitsolution.vinafoodservice.incident.api;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-12 a de bout en bout sur PostgreSQL réel : démasquages consignés au-delà du seuil du tenant → événement ouvert, rubriques
 * préremplies (CA-1) et signalement préparé (CA-2) ; un seul par fenêtre (CA-3) ; rubriques complétées puis clôture (CA-4) ; isolation.
 */
class IncidentControllerTest extends IntegrationPostgres {

    private static final String EVENEMENTS = "/api/v1/securite/evenements";
    private final UUID locataire = UUID.randomUUID();
    private final String responsable = Jetons.porteur(locataire, "securite.evenements.gerer", "notification.administrer");

    @Autowired
    private ConsignerConsultationGestionnaire consignation;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitSignalerPuisSuivreUnAccesAnormalJusquASaCloture() throws Exception {
        // Arrange
        envoyer("/api/v1/securite/seuils", "{\"seuil\": 3, \"fenetreMinutes\": 60}").andExpect(status().isNoContent());
        envoyer("/api/v1/notifications/destinataires", "{\"destinataires\": {\"EVENEMENT_SECURITE\": [\"rssi@exemple.ca\"]}}")
                .andExpect(status().isNoContent());

        // Act
        IntStream.rangeClosed(1, 5).forEach(rang -> demasquer("acteur-curieux"));

        // Assert
        String registre = lire(EVENEMENTS).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].statut").value("OUVERT"))
                .andExpect(jsonPath("$.elements[0].acteurEnCause").value("acteur-curieux"))
                .andExpect(jsonPath("$.elements[0].rubriques.personnesConcernees").value(4)).andReturn().getResponse().getContentAsString();
        lire("/api/v1/notifications").andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].type").value("EVENEMENT_SECURITE"));
        String id = JsonPath.read(registre, "$.elements[0].id");
        envoyer(EVENEMENTS + "/" + id + "/rubriques", "{\"renseignementsVises\": \"Identifiants de 4 dossiers\", \"circonstances\": "
                + "\"Session partagée\", \"periodeDebut\": \"2026-11-12T20:00:00Z\", \"periodeFin\": \"2026-11-12T21:00:00Z\", "
                + "\"priseConnaissance\": \"2026-11-12T21:00:00Z\", \"personnesConcernees\": 4, \"personnesAuQuebec\": 4, "
                + "\"mesures\": \"Compte suspendu\"}").andExpect(status().isNoContent());
        envoyer(EVENEMENTS + "/" + id + "/cloture", "{\"causes\": \"\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("causes"));
        envoyer(EVENEMENTS + "/" + id + "/cloture", "{\"causes\": \"Session partagée\", \"actions\": \"Compte suspendu\", "
                + "\"mesuresPreventives\": \"Verrouillage automatique\"}").andExpect(status().isNoContent());
        lire(EVENEMENTS + "/" + id).andExpect(jsonPath("$.statut").value("CLOS")).andExpect(jsonPath("$.rubriques.mesures").value("Compte suspendu"))
                .andExpect(jsonPath("$.rapport.causes").value("Session partagée"));
        envoyer(EVENEMENTS + "/" + id + "/cloture", "{\"causes\": \"a\", \"actions\": \"b\", \"mesuresPreventives\": \"c\"}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("incident.evenement-clos"));
        lire("/api/v1/audit/configuration?famille=incident.evenement").andExpect(status().isForbidden());
    }

    @Test
    void doitAppliquerLeSeuilDeLaPlateformeEtIsolerLesTenants() throws Exception {
        // Arrange
        IntStream.rangeClosed(1, 5).forEach(rang -> demasquer("acteur-ordinaire"));

        // Act
        ResultActions seuils = lire("/api/v1/securite/seuils");

        // Assert
        seuils.andExpect(jsonPath("$.seuil").value(20)).andExpect(jsonPath("$.estParDefaut").value(true));
        lire(EVENEMENTS).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get(EVENEMENTS + "/" + UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, responsable)).andExpect(status().isNotFound());
        envoyer("/api/v1/securite/seuils", "{\"seuil\": 0}").andExpect(status().isBadRequest());
        mvc.perform(get(EVENEMENTS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "patient.lire"))).andExpect(status().isForbidden());
    }

    private void demasquer(String acteur) {
        transaction.executeWithoutResult(etat -> consignation.traiter(new ConsignerConsultationCommande(new LocataireId(locataire),
                new Acteur(acteur), new ConsignerConsultationCommande.Objet(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(),
                UUID.randomUUID()), Optional.of("Vérification"))));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, responsable));
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, responsable).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
