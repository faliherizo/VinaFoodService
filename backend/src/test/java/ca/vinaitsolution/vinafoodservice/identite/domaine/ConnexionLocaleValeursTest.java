package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionLocaleInactive;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.LienReinitialisationInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EtatCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur de la connexion locale : secrets masqués, formes contrôlées (VM-02, grille OWASP V16). */
class ConnexionLocaleValeursTest {

    private static final String JETON = "a".repeat(43);

    @Test
    void doitMasquerLesSecretsDansToString() {
        // Act
        String texte = String.join(" ", new MotDePasse("Secret-2026").toString(), new JetonReinitialisation(JETON).toString(),
                new EmpreinteMotDePasse("$argon2id$v=19$secret").toString(), new CourrielCompte("j.tremblay@exemple.qc.ca").toString());

        // Assert
        assertThat(texte).doesNotContain("Secret-2026", JETON, "argon2id", "tremblay").contains("***");
    }

    @Test
    void doitRendreLesSecretsAuSeulAppelExplicite() {
        // Act
        String revele = new MotDePasse("Secret-2026").reveler() + new JetonReinitialisation(JETON).reveler()
                + new CourrielCompte("j.tremblay@exemple.qc.ca").reveler() + new EmpreinteMotDePasse("e").valeur();

        // Assert
        assertThat(revele).isEqualTo("Secret-2026" + JETON + "j.tremblay@exemple.qc.ca" + "e");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void doitExigerUnMotDePasse(String saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotDePasse(saisi))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("motDePasse", "identite.mot-de-passe.requis")));
    }

    @Test
    void doitBornerLeMotDePasseAvantToutHachage() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotDePasse("a".repeat(1025)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("motDePasse", "identite.mot-de-passe.longueur-maximale")));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"court", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa!"})
    void doitRefuserUnJetonMalForme(String saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new JetonReinitialisation(saisi));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sans-arobase", "a b@c.ca", "x@y", "a@b.c\nBcc: z@z.ca"})
    void doitRefuserUnCourrielMalForme(String saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CourrielCompte(saisi));
    }

    @Test
    void doitRefuserUnCourrielTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CourrielCompte("a@" + "b".repeat(250) + ".ca"));
    }

    @Test
    void doitComparerCourrielsEtEmpreintesParLeurValeur() {
        // Act
        boolean memes = new CourrielCompte("a@b.ca").equals(new CourrielCompte("a@b.ca"))
                && new EmpreinteMotDePasse("x").equals(new EmpreinteMotDePasse("x"))
                && new CourrielCompte("a@b.ca").hashCode() == new CourrielCompte("a@b.ca").hashCode()
                && new EmpreinteMotDePasse("x").hashCode() == new EmpreinteMotDePasse("x").hashCode();

        // Assert
        assertThat(memes).isTrue();
        assertThat(new CourrielCompte("a@b.ca")).isNotEqualTo(new CourrielCompte("c@b.ca")).isNotEqualTo("a@b.ca");
        assertThat(new EmpreinteMotDePasse("x")).isNotEqualTo(new EmpreinteMotDePasse("y")).isNotEqualTo("x");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void doitRefuserUneEmpreinteAbsente(String valeur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EmpreinteMotDePasse(valeur));
    }

    @Test
    void doitNormaliserLeCodeDOrganisation() {
        // Act
        CodeOrganisation code = new CodeOrganisation("  CAMP-NORD ");

        // Assert
        assertThat(code.valeur()).isEqualTo("camp-nord");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-debut", "a b", "é"})
    void doitRefuserUnCodeDOrganisationMalForme(String saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeOrganisation(saisi))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().champ()).isEqualTo("organisation"));
    }

    static Stream<Arguments> etatsIncoherents() {
        return Stream.of(Arguments.of(null, 0, 0, Optional.empty()), Arguments.of(Optional.empty(), 0, 0, null),
                Arguments.of(Optional.empty(), -1, 0, Optional.empty()), Arguments.of(Optional.empty(), 0, -1, Optional.of(Instant.EPOCH)));
    }

    @ParameterizedTest
    @MethodSource("etatsIncoherents")
    void doitRefuserUnEtatDeCompteIncoherent(Optional<EmpreinteMotDePasse> empreinte, int generation, int echecs,
                                             Optional<Instant> verrouillage) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EtatCompteLocal(empreinte, generation, echecs, verrouillage));
    }

    @Test
    void doitPorterDesCodesStables() {
        // Act
        String codes = String.join(",", new ConnexionRefusee().code(), new LienReinitialisationInvalide().code(),
                new ConnexionLocaleInactive().code());

        // Assert
        assertThat(codes).isEqualTo("identite.connexion.refusee,identite.reinitialisation.lien-invalide,identite.connexion-locale.inactive");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void doitRefuserUneCleDeDebitSansValeur(String valeur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CleDebit(CleDebit.Portee.ORIGINE, valeur));
    }

    @Test
    void doitExigerLaPorteeDUneCleDeDebit() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new CleDebit(null, "203.0.113.7"));
    }

    @Test
    void doitTaireLOrigineEtLIdentifiantDUneCleDeDebit() {
        // Act
        String texte = new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, "203.0.113.7/jtremblay").toString();

        // Assert
        assertThat(texte).isEqualTo("CleDebit[ORIGINE_IDENTIFIANT]");
    }
}
