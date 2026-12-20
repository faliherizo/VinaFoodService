package ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-57 : le compte local de démonstration s'ouvre avec le mot de passe DE DÉMONSTRATION documenté (docs/connexion-demonstration.md),
 * public et fictif. L'empreinte du changeset d'origine était restée celle du socle : le changeset correctif la remplace, pour le
 * contexte demo comme pour le contexte volume (plan JMeter vm13).
 */
class MotDePasseDemonstrationTest {

    /** Mot de passe documenté du compte local de démonstration : public, jamais utilisé hors du profil local. */
    private static final String MOT_DE_PASSE_DOCUMENTE = "Demo-VinaFoodService-2026!";
    private static final Pattern EMPREINTE = Pattern.compile("SET empreinte_mot_de_passe = '(\\$argon2id\\$[^']+)'");
    private static final Pattern EMPREINTE_ORIGINE = Pattern.compile("'(\\$argon2id\\$[^']+)'\\);");
    private static final Argon2PasswordEncoder ENCODEUR = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Test
    void lEmpreinteDuCorrectifReconnaitLeMotDePasseDocumentePourChaqueContexte() {
        // Arrange
        List<String> empreintes = toutes(EMPREINTE, lire("db/changelog/identite/mot-de-passe-demonstration.sql"));

        // Act
        List<Boolean> reconnus = empreintes.stream().map(empreinte -> ENCODEUR.matches(MOT_DE_PASSE_DOCUMENTE, empreinte)).toList();

        // Assert
        assertThat(reconnus).containsExactly(true, true);
    }

    @Test
    void lEmpreinteDOrigineNeReconnaitPasLeMotDePasseDocumente() {
        // Arrange
        List<String> origines = toutes(EMPREINTE_ORIGINE, lire("db/changelog/identite/connexion-locale.sql"));

        // Act
        boolean reconnu = ENCODEUR.matches(MOT_DE_PASSE_DOCUMENTE, origines.getFirst());

        // Assert
        assertThat(origines).hasSize(1);
        assertThat(reconnu).isFalse();
    }

    private static List<String> toutes(Pattern motif, String texte) {
        Matcher trouve = motif.matcher(texte);
        return trouve.results().map(resultat -> resultat.group(1)).toList();
    }

    private static String lire(String ressource) {
        try (InputStream flux = MotDePasseDemonstrationTest.class.getClassLoader().getResourceAsStream(ressource)) {
            assertThat(flux).as(ressource).isNotNull();
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }
}
