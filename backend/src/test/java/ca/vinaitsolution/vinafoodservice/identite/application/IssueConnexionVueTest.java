package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Issue d'un mot de passe juste (VM-06, ADR 0045) : une session OU un défi, jamais les deux — un jeton rendu avec un défi en attente
 * contournerait le second facteur — ni aucun des deux.
 */
class IssueConnexionVueTest {

    private static final SessionLocaleVue SESSION = new SessionLocaleVue("jeton-de-session", Instant.EPOCH);
    private static final IssueConnexionVue.Defi DEFI = new IssueConnexionVue.Defi("defi-a-relever", Instant.EPOCH);

    @Test
    void doitRefuserUneSessionAccompagneeDUnDefi() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new IssueConnexionVue(Optional.of(SESSION), Optional.of(DEFI)));
    }

    @Test
    void doitRefuserUneIssueSansSessionNiDefi() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new IssueConnexionVue(Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRendreLeDefiSeulSansDivulguerSaValeur() {
        // Act
        IssueConnexionVue issue = IssueConnexionVue.secondFacteur(DEFI);

        // Assert
        assertThat(issue.session()).isEmpty();
        assertThat(issue.defi()).contains(DEFI);
        assertThat(issue.toString()).doesNotContain("defi-a-relever");
    }
}
