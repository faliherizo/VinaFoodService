package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.empreinte.adaptateur.EmpreinteSha256Adaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.export.adaptateur.CsvJournalAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.export.adaptateur.JsonJournalAdaptateur;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Empreinte SHA-256 et formats d'export du journal (MT-05, règles 3 et 5) : CSV protégé contre l'injection de formule, JSON. */
class EmpreinteEtFormatsJournalTest {

    private static final EntreeJournalVue ENTREE = new EntreeJournalVue(1, Instant.parse("2026-11-12T13:00:00Z"), "admin-1",
            "referentiel.catalogue.creer", "c-1", 1, new TreeMap<>(Map.of("code", "=SOMME(A1)", "libelles.fr-CA", "Prog")),
            new EntreeJournalVue.Chainage("0".repeat(64), "ab"));

    @Test
    void doitCalculerLEmpreinteSha256Hexadecimale() {
        // Act
        String empreinte = new EmpreinteSha256Adaptateur(EmpreinteSha256Adaptateur.SHA_256).empreinte("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void doitSignalerUnAlgorithmeIndisponible() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new EmpreinteSha256Adaptateur("INCONNU").empreinte("abc"));
    }

    @Test
    void doitProduireUnCsvAvecLaVerificationEtSansFormuleExecutable() {
        // Act
        byte[] contenu = new CsvJournalAdaptateur().produire(List.of(ENTREE), new VerificationChaineVue(false, 3, Optional.of(2L)));

        // Assert
        String texte = new String(contenu, StandardCharsets.UTF_8);
        assertThat(texte).startsWith("﻿\"chaine_integre\";\"false\";\"entrees\";\"3\";\"premier_rang_altere\";\"2\"\r\n")
                .contains("\"code==SOMME(A1) | libelles.fr-CA=Prog\"")
                .contains("\"referentiel.catalogue.creer\"").endsWith("\"ab\"\r\n");
        assertThat(new CsvJournalAdaptateur().format()).isEqualTo("CSV");
    }

    @Test
    void doitNeutraliserUneCelluleCommencantParUnSigneDeFormule() {
        // Act
        byte[] contenu = new CsvJournalAdaptateur().produire(List.of(new EntreeJournalVue(1, ENTREE.horodatage(), "=admin", "\ta.b.c", "-o",
                1, new TreeMap<>(), ENTREE.chainage())), new VerificationChaineVue(true, 1, Optional.empty()));

        // Assert
        assertThat(new String(contenu, StandardCharsets.UTF_8)).contains("\"'=admin\"").contains("\"'-o\"").contains("\"'\ta.b.c\"").contains("\"premier_rang_altere\";\"\"");
    }

    @Test
    void doitProduireUnDocumentJsonAvecVerificationEtEntrees() {
        // Arrange
        JsonMapper json = JsonMapper.builder().build();

        // Act
        byte[] contenu = new JsonJournalAdaptateur(json).produire(List.of(ENTREE), new VerificationChaineVue(true, 1, Optional.empty()));

        // Assert
        JsonNode document = json.readTree(contenu);
        assertThat(document.path("verification").path("estIntegre").asBoolean()).isTrue();
        assertThat(document.path("entrees").get(0).path("contenu").path("libelles.fr-CA").asString()).isEqualTo("Prog");
        assertThat(document.path("entrees").get(0).path("empreintePrecedente").asString()).hasSize(64);
        assertThat(new JsonJournalAdaptateur(json).produire(List.of(), new VerificationChaineVue(false, 2, Optional.of(2L))))
                .asString(StandardCharsets.UTF_8).contains("\"premierRangAltere\":2");
        assertThat(new JsonJournalAdaptateur(json).format()).isEqualTo("JSON");
    }
}
