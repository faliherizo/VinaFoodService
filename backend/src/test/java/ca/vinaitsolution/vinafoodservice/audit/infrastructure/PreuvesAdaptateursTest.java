package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.AttestationIsolementVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.DossierPreuvesVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.FichierJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TableIsolementVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.isolement.dialecte.postgresql.adaptateur.InspectionIsolementPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.preuves.adaptateur.ArchivePreuvesZipAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Inspection réelle du catalogue avec le rôle applicatif (CA-2) et archive du dossier de preuves (CA-3) : pièces, CSV cité,
 * empreintes du manifeste exactes, échec d'écriture signalé.
 */
class PreuvesAdaptateursTest extends IntegrationPostgres {

    private static final Instant MAINTENANT = Instant.parse("2026-11-12T21:00:00Z");

    @Autowired
    private InspectionIsolementPostgresqlAdaptateur inspection;

    @Autowired
    private ArchivePreuvesZipAdaptateur archive;

    @Autowired
    private JsonMapper json;

    @Test
    void doitConstaterQueChaqueTableDuTenantEstIsoleeEtQueLeRoleNeContournePasLaRls() {
        // Act
        List<TableIsolementVue> tables = inspection.tables();

        // Assert
        assertThat(tables).extracting(TableIsolementVue::table).contains("identite.utilisateur", "audit.consultation_sensible", "locataire.locataire");
        assertThat(tables).allSatisfy(table -> assertThat(table.estIsolee()).as(table.table()).isTrue());
        assertThat(tables).filteredOn(table -> table.table().equals("audit.consultation_sensible"))
                .singleElement().extracting(TableIsolementVue::suppression).isEqualTo(false);
        assertThat(inspection.roleContourneLaRls()).isFalse();
    }

    @Test
    void doitAssemblerLesPiecesEtUnManifesteDEmpreintesExactes() throws Exception {
        // Arrange
        ConsultationVue consultation = new ConsultationVue(UUID.randomUUID(), "admin-1", "DEMASQUAGE_IDENTIFIANT", UUID.randomUUID(),
                UUID.randomUUID(), Optional.of("Vérification, \"urgente\""), MAINTENANT);
        DossierPreuvesVue dossier = new DossierPreuvesVue(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 12),
                new FichierJournalVue("journal", "CSV", "rang,domaine\r\n".getBytes(StandardCharsets.UTF_8)), List.of(consultation),
                new AttestationIsolementVue(true, true, List.of(), MAINTENANT));

        // Act
        Map<String, byte[]> pieces = lire(archive.assembler(dossier));

        // Assert
        assertThat(pieces).containsOnlyKeys("journal-configuration.csv", "consultations-sensibles.csv", "attestation-isolement.json",
                "manifeste.json");
        assertThat(new String(pieces.get("consultations-sensibles.csv"), StandardCharsets.UTF_8))
                .startsWith("id,acteur,nature,personne_id,element_id,motif,horodatage\r\n").contains(",\"Vérification, \"\"urgente\"\"\",");
        JsonNode manifeste = json.readTree(pieces.get("manifeste.json"));
        assertThat(manifeste.get("periode").get("fin").asString()).isEqualTo("2026-11-12");
        manifeste.get("pieces").forEach(piece -> assertThat(piece.get("sha256").asString())
                .isEqualTo(sha256(pieces.get(piece.get("fichier").asString()))));
    }

    @Test
    void doitSignalerUneArchiveImpossibleAEcrire() {
        // Arrange
        OutputStream enPanne = new OutputStream() {
            @Override
            public void write(int octet) throws IOException {
                throw new IOException("disque plein");
            }
        };

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> ArchivePreuvesZipAdaptateur.ecrire(enPanne,
                Map.of("a.csv", new byte[] {1})));
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        byte[] contenu = {1};

        // Act & Assert
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> ArchivePreuvesZipAdaptateur.empreinte("SHA-999", contenu));
    }

    private static Map<String, byte[]> lire(byte[] zip) throws IOException {
        Map<String, byte[]> pieces = new LinkedHashMap<>();
        try (ZipInputStream entrees = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = entrees.getNextEntry(); entree != null; entree = entrees.getNextEntry()) {
                pieces.put(entree.getName(), entrees.readAllBytes());
            }
        }
        return pieces;
    }

    private static String sha256(byte[] contenu) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
