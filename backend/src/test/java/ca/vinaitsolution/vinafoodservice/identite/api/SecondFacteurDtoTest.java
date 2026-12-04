package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.CodesSecoursReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ConfirmationEnrolementDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.DefiSecondFacteurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EnrolementReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ReauthentificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SecondFacteurDemande;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Grille OWASP V7.1 / V16 (VM-06, ADR 0045) : ni code TOTP, ni code de secours, ni défi, ni clé TOTP, ni URL {@code otpauth}, ni
 * matrice du QR dans le {@code toString()} d'une demande ou d'une réponse du second facteur — un journal ne doit jamais pouvoir
 * rejouer un second facteur.
 */
class SecondFacteurDtoTest {

    private static final String CODE = "492039";
    private static final String DEFI = "0b5Yl3pXnqVm8w1kPZr4sTq2uHcJdEaF6gNiLoMyRvA";
    private static final String CLE = "JBSW Y3DP EHPK 3PXP";
    private static final String URI = "otpauth://totp/VinaFoodService:jtremblay?secret=JBSWY3DPEHPK3PXP";
    private static final String SECOURS = "7KQ2-9XMP-4RTA";

    @Test
    void doitMasquerCodesDefiEtSecretDuSecondFacteur() {
        // Act
        String texte = String.join(" ", new SecondFacteurDemande("camp-nord", DEFI, CODE).toString(),
                new ConfirmationEnrolementDemande(CODE, "Secret-Ressaisi-2026").toString(),
                new ReauthentificationDemande("Secret-Ressaisi-2026").toString(),
                new DefiSecondFacteurReponse(DEFI, Instant.EPOCH).toString(),
                new CodesSecoursReponse(List.of(SECOURS, "3HJW-8NVB-6CDE")).toString(),
                new EnrolementReponse(CLE, URI, List.of("1010101", "0101010")).toString());

        // Assert
        assertThat(texte).doesNotContain(CODE, "Secret-Ressaisi-2026", DEFI, CLE, "JBSWY3DPEHPK3PXP", "otpauth", SECOURS, "3HJW", "1010101").contains("***");
    }
}
