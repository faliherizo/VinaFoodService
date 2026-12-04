package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.CompteLocalDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouveauMotDePasseDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionLocaleReponse;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Grille OWASP V16 (VM-02) : ni mot de passe, ni jeton, ni courriel dans le {@code toString()} d'une demande ou d'une réponse. */
class ConnexionLocaleDtoTest {

    @Test
    void doitMasquerLesSecretsDesDemandesEtReponses() {
        // Act
        String texte = String.join(" ", new SessionLocaleDemande("camp-nord", "jtremblay", "Secret-2026").toString(),
                new NouveauMotDePasseDemande("camp-nord", "jeton-du-lien", "Secret-2027").toString(),
                new SessionLocaleReponse("jeton-de-session", Instant.EPOCH).toString(),
                new CompteLocalDemande("j.tremblay@exemple.qc.ca").toString());

        // Assert
        assertThat(texte).doesNotContain("Secret-2026", "Secret-2027", "jeton-du-lien", "jeton-de-session", "j.tremblay")
                .contains("camp-nord", "***");
    }
}
