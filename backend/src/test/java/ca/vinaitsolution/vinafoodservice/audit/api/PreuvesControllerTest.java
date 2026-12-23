package ca.vinaitsolution.vinafoodservice.audit.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-09 c de bout en bout : journal des consultations du tenant seulement, filtré (CA-1, CA-T), période refusée (CA-4), attestation
 * d'isolement conforme (CA-2), dossier de preuves complet et journalisé (CA-3), permissions exigées.
 */
class PreuvesControllerTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final String responsable = Jetons.porteur(locataire, "audit.consultations.lire", "audit.preuves.exporter",
            "audit.configuration.lire", "audit.configuration.exporter");
    private final String aujourdhui = LocalDate.now(ZoneId.of("America/Toronto")).toString();

    @Test
    void doitListerLesConsultationsDuTenantSeulementEtFiltrerParActeur() throws Exception {
        // Arrange
        consigner(locataire, "admin-1", "Vérification d'identité");
        consigner(locataire, "admin-2", null);
        consigner(UUID.randomUUID(), "admin-1", "Autre tenant");

        // Act
        ResultActions reponse = lire(responsable, "/api/v1/audit/consultations?acteur=admin-1");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].motif").value("Vérification d'identité"))
                .andExpect(jsonPath("$.elements[0].nature").value("DEMASQUAGE_IDENTIFIANT"));
        lire(responsable, "/api/v1/audit/consultations?debut=" + aujourdhui + "&fin=" + aujourdhui).andExpect(jsonPath("$.total").value(2));
        lire(responsable, "/api/v1/audit/consultations?debut=2026-11-12&fin=2026-11-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("fin"));
    }

    @Test
    void doitIgnorerUnActeurFaitDEspacesSeulement() throws Exception {
        // Arrange
        consigner(locataire, "admin-1", "Vérification d'identité");
        consigner(locataire, "admin-2", null);

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/audit/consultations").param("acteur", "  ")
                .header(HttpHeaders.AUTHORIZATION, responsable));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void doitAttesterUnIsolementConforme() throws Exception {
        // Act
        ResultActions reponse = lire(responsable, "/api/v1/audit/isolement");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estConforme").value(true))
                .andExpect(jsonPath("$.roleSansContournement").value(true));
    }

    @Test
    void doitRemettreUnDossierDePreuvesCompletEtJournaliserSonExport() throws Exception {
        // Arrange
        consigner(locataire, "admin-1", "Vérification d'identité");

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/audit/preuves").header(HttpHeaders.AUTHORIZATION, responsable)
                .contentType(MediaType.APPLICATION_JSON).content("{\"debut\": \"" + aujourdhui + "\", \"fin\": \"" + aujourdhui + "\"}"));

        // Assert
        reponse.andExpect(status().isOk());
        assertThat(entrees(reponse.andReturn().getResponse().getContentAsByteArray())).containsExactly("journal-configuration.csv",
                "consultations-sensibles.csv", "attestation-isolement.json", "manifeste.json");
        lire(responsable, "/api/v1/audit/configuration?famille=audit.journal").andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitVerserAuDossierLesConsultationsDeToutesLesPages() throws Exception {
        // Arrange
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, horodatage) "
                + "SELECT :l, gen_random_uuid(), 'admin-1', 'DEMASQUAGE_IDENTIFIANT', gen_random_uuid(), gen_random_uuid(), now() "
                + "FROM generate_series(1, 101)").param("l", locataire).update();

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/audit/preuves").header(HttpHeaders.AUTHORIZATION, responsable)
                .contentType(MediaType.APPLICATION_JSON).content("{\"debut\": \"" + aujourdhui + "\", \"fin\": \"" + aujourdhui + "\"}"));

        // Assert
        reponse.andExpect(status().isOk());
        assertThat(piece(reponse.andReturn().getResponse().getContentAsByteArray(), "consultations-sensibles.csv").split("\r\n"))
                .hasSize(1 + 101);
    }

    @Test
    void doitRefuserUnDossierDePlusDeDixMilleConsultations() throws Exception {
        // Arrange
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, horodatage) "
                + "SELECT :l, gen_random_uuid(), 'admin-1', 'DEMASQUAGE_IDENTIFIANT', gen_random_uuid(), gen_random_uuid(), now() "
                + "FROM generate_series(1, 10001)").param("l", locataire).update();

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/audit/preuves").header(HttpHeaders.AUTHORIZATION, responsable)
                .contentType(MediaType.APPLICATION_JSON).content("{\"debut\": \"" + aujourdhui + "\", \"fin\": \"" + aujourdhui + "\"}"));

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("audit.preuves.trop-volumineux"));
    }

    @Test
    void doitExigerLesPermissions() throws Exception {
        // Arrange
        String autre = Jetons.porteur(locataire, "recette.lire");

        // Act
        ResultActions reponse = lire(autre, "/api/v1/audit/consultations");

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(autre, "/api/v1/audit/isolement").andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/audit/preuves").header(HttpHeaders.AUTHORIZATION, autre).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private static void consigner(UUID tenant, String acteur, String motif) {
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, motif, horodatage) "
                + "VALUES (:l, :id, :a, 'DEMASQUAGE_IDENTIFIANT', :p, :e, :m, now())").param("l", tenant).param("id", UUID.randomUUID())
                .param("a", acteur).param("p", UUID.randomUUID()).param("e", UUID.randomUUID()).param("m", motif).update();
    }

    private static String piece(byte[] zip, String nom) throws Exception {
        try (ZipInputStream flux = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = flux.getNextEntry(); entree != null; entree = flux.getNextEntry()) {
                if (entree.getName().equals(nom)) {
                    return new String(flux.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return "";
    }

    private static List<String> entrees(byte[] zip) throws Exception {
        List<String> noms = new ArrayList<>();
        try (ZipInputStream flux = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = flux.getNextEntry(); entree != null; entree = flux.getNextEntry()) {
                noms.add(entree.getName());
            }
        }
        return noms;
    }
}
