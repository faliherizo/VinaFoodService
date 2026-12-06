package ca.vinaitsolution.vinafoodservice.audit.domaine;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.PermissionAudit;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Trace d'une saisie opérationnelle (VF-31, EF-62) : nature « module.saisie », objet borné, contenu borné et trié. */
class TracesSaisiesDomaineTest {

    private static final TraceSaisie.Signature SIGNATURE = new TraceSaisie.Signature(new Acteur("chef"),
            Instant.parse("2026-12-05T15:00:00Z"));
    private static final TraceSaisie.Repere REPERE = new TraceSaisie.Repere("objet", Optional.empty(), Optional.empty());

    @Test
    void doitBornerEtTrierLeContenu() {
        // Arrange
        Map<String, String> contenu = new HashMap<>();
        IntStream.range(0, TraceSaisie.CONTENU_MAX + 5).forEach(rang -> contenu.put(String.format("champ%03d", rang), "v"));
        contenu.put("champ000", "x".repeat(TraceSaisie.TEXTE_MAX + 10));

        // Act
        TraceSaisie trace = new TraceSaisie(UUID.randomUUID(), "prevision.presence-reelle", REPERE, Optional.empty(), new TreeMap<>(
                contenu), SIGNATURE);

        // Assert
        assertThat(trace.contenu()).hasSize(TraceSaisie.CONTENU_MAX);
        assertThat(trace.contenu().firstKey()).isEqualTo("champ000");
        assertThat(trace.contenu().get("champ000")).hasSize(TraceSaisie.TEXTE_MAX);
        assertThat(trace.contenu()).doesNotContainKey("champ060");
    }

    @ParameterizedTest
    @ValueSource(strings = {"presence", "Prevision.presence", "prevision.", ".presence", "prevision.presence.reelle"})
    void doitRefuserUneNatureMalFormee(String nature) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TraceSaisie(UUID.randomUUID(), nature, REPERE, Optional.empty(),
                new TreeMap<>(), SIGNATURE));
    }

    @Test
    void doitRefuserUneNatureTropLongue() {
        // Arrange
        String nature = "prevision." + "a".repeat(80);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TraceSaisie(UUID.randomUUID(), nature, REPERE, Optional.empty(),
                new TreeMap<>(), SIGNATURE));
    }

    @Test
    void doitRefuserUnObjetVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TraceSaisie.Repere(" ", Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRefuserUnObjetTropLong() {
        // Arrange
        String objet = "o".repeat(TraceSaisie.OBJET_MAX + 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TraceSaisie.Repere(objet, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitPublierLesPermissionsDuJournalDesSaisies() {
        // Act
        String lire = PermissionAudit.SAISIES_LIRE.code();

        // Assert
        assertThat(lire).isEqualTo("audit.saisies.lire");
        assertThat(PermissionAudit.SAISIES_IDENTIFIER.code()).isEqualTo("audit.saisies.identifier");
    }
}
