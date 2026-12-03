package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Rattachement et invitation (MT-12 a, CA-8 ; ADR 0036). */
class RattachementDomaineTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-25T12:00:00Z");
    private static final String SECRET = "A".repeat(43);

    @Test
    void doitEmettreUneInvitationDe72Heures() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay");

        // Act
        InvitationRattachement invitation = InvitationRattachement.emettre(utilisateur, "empreinte-1", MAINTENANT);

        // Assert
        assertThat(invitation.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofHours(72)));
        assertThat(invitation.empreinte()).isEqualTo("empreinte-1");
        assertThat(invitation.utilisateur()).isEqualTo(utilisateur.id());
    }

    @ParameterizedTest
    @CsvSource({"0,false", "259199,false", "259200,true", "259201,true"})
    void doitExpirerALaSecondePres(long secondes, boolean estExpiree) {
        // Arrange
        InvitationRattachement invitation = InvitationRattachement.emettre(
                IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay"), "empreinte-1", MAINTENANT);

        // Act
        boolean resultat = invitation.estExpiree(MAINTENANT.plusSeconds(secondes));

        // Assert
        assertThat(resultat).isEqualTo(estExpiree);
    }

    @Test
    void doitTaireLesSecrets() {
        // Act
        String texte = new CodeInvitation(SECRET) + " " + new ReferenceExterne("https://f/", "abc");

        // Assert
        assertThat(texte).isEqualTo("CodeInvitation[***] ReferenceExterne[***]");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"court", "é"})
    void doitRefuserUnCodeMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeInvitation(code));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"deux mots", "é"})
    void doitRefuserUnSujetExterneMalForme(String sujet) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ReferenceExterne("https://f/", sujet));
    }

    static Stream<ThrowingCallable> absents() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UtilisateurId utilisateur = new UtilisateurId(UUID.randomUUID());
        IdentiteExterneId id = new IdentiteExterneId(UUID.randomUUID());
        ReferenceExterne reference = new ReferenceExterne("https://f/", "abc");
        return Stream.of(() -> new IdentiteExterneId(null), () -> new ReferenceExterne(null, "abc"),
                () -> new IdentiteExterne(null, locataire, utilisateur, reference), () -> new IdentiteExterne(id, null, utilisateur, reference),
                () -> new IdentiteExterne(id, locataire, null, reference), () -> new IdentiteExterne(id, locataire, utilisateur, null),
                () -> new InvitationRattachement(null, utilisateur, "x", MAINTENANT),
                () -> new InvitationRattachement(locataire, null, "x", MAINTENANT),
                () -> new InvitationRattachement(locataire, utilisateur, null, MAINTENANT),
                () -> new InvitationRattachement(locataire, utilisateur, "x", null));
    }

    @ParameterizedTest
    @MethodSource("absents")
    void doitExigerChaquePartie(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
