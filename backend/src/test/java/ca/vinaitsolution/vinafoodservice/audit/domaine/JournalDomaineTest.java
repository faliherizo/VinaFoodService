package ca.vinaitsolution.vinafoodservice.audit.domaine;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.ContenuTropVolumineux;
import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.ExportJournalTropVolumineux;
import ca.vinaitsolution.vinafoodservice.audit.domaine.service.ChaineEmpreintes;
import ca.vinaitsolution.vinafoodservice.audit.domaine.service.Differences;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.PermissionAudit;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.audit.doublure.JournalFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Domaine du journal de configuration (MT-05) : domaine, modification, maillons chaînés, vérification, différences. */
class JournalDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Modification CATALOGUE = JournalFabrique.modification("referentiel.catalogue.creer", "c-1",
            Map.of("code", "programme", "libelles.fr-CA", "Programmes"));

    @Test
    void doitChainerLeMaillonSuivantSurLaTete() {
        // Act
        EntreeJournalConfiguration entree = JournalFabrique.entree(LOCATAIRE, TeteChaine.INITIALE, CATALOGUE, 1);

        // Assert
        assertThat(entree.rang()).isEqualTo(1);
        assertThat(entree.chainage().precedente()).isEqualTo("0".repeat(64));
        assertThat(entree.chainage().empreinte()).isNotBlank();
        assertThat(entree.estIntegre(JournalFabrique.EMPREINTE)).isTrue();
        assertThat(entree.modification().domaine().famille()).isEqualTo("referentiel.catalogue");
    }

    @Test
    void doitResterIntegreApresRelectureALaMicroseconde() {
        // Arrange
        EntreeJournalConfiguration ecrite = EntreeJournalConfiguration.suivante(LOCATAIRE, TeteChaine.INITIALE,
                new EntreeJournalConfiguration.Contexte(JournalFabrique.LE.plusNanos(123_456_789), CATALOGUE, 1), JournalFabrique.EMPREINTE);

        // Act
        EntreeJournalConfiguration relue = new EntreeJournalConfiguration(LOCATAIRE, 1, JournalFabrique.LE.plusNanos(123_456_000), CATALOGUE, 1,
                ecrite.chainage());

        // Assert
        assertThat(relue.estIntegre(JournalFabrique.EMPREINTE)).isTrue();
        assertThat(ecrite.horodatage()).isEqualTo(JournalFabrique.LE.plusNanos(123_456_000));
    }

    @Test
    void doitDeclarerIntegreUneChaineIntacte() {
        // Arrange
        EntreeJournalConfiguration premiere = JournalFabrique.entree(LOCATAIRE, TeteChaine.INITIALE, CATALOGUE, 1);
        EntreeJournalConfiguration seconde = JournalFabrique.entree(LOCATAIRE, JournalFabrique.apres(premiere), CATALOGUE, 2);

        // Act
        Optional<Long> altere = ChaineEmpreintes.premierRangAltere(TeteChaine.INITIALE, List.of(premiere, seconde), JournalFabrique.EMPREINTE);

        // Assert
        assertThat(altere).isEmpty();
        assertThat(ChaineEmpreintes.premierRangAltere(TeteChaine.INITIALE, List.of(), JournalFabrique.EMPREINTE)).isEmpty();
    }

    @Test
    void doitSignalerUnContenuModifieApresCoup() {
        // Arrange
        EntreeJournalConfiguration premiere = JournalFabrique.entree(LOCATAIRE, TeteChaine.INITIALE, CATALOGUE, 1);
        EntreeJournalConfiguration seconde = JournalFabrique.entree(LOCATAIRE, JournalFabrique.apres(premiere), CATALOGUE, 2);
        EntreeJournalConfiguration retouchee = new EntreeJournalConfiguration(LOCATAIRE, seconde.rang(), seconde.horodatage(),
                JournalFabrique.modification("referentiel.catalogue.creer", "c-1", Map.of("code", "autre")), 2, seconde.chainage());

        // Act
        Optional<Long> altere = ChaineEmpreintes.premierRangAltere(TeteChaine.INITIALE, List.of(premiere, retouchee),
                JournalFabrique.EMPREINTE);

        // Assert
        assertThat(altere).contains(2L);
    }

    @Test
    void doitSignalerUnMaillonSupprimeOuDetache() {
        // Arrange
        EntreeJournalConfiguration premiere = JournalFabrique.entree(LOCATAIRE, TeteChaine.INITIALE, CATALOGUE, 1);
        EntreeJournalConfiguration seconde = JournalFabrique.entree(LOCATAIRE, JournalFabrique.apres(premiere), CATALOGUE, 2);
        EntreeJournalConfiguration troisieme = JournalFabrique.entree(LOCATAIRE, JournalFabrique.apres(seconde), CATALOGUE, 3);
        EntreeJournalConfiguration detachee = JournalFabrique.entree(LOCATAIRE, new TeteChaine(1, "f".repeat(64)), CATALOGUE, 2);

        // Act
        Optional<Long> trou = ChaineEmpreintes.premierRangAltere(TeteChaine.INITIALE, List.of(premiere, troisieme), JournalFabrique.EMPREINTE);

        // Assert
        assertThat(trou).contains(2L);
        assertThat(ChaineEmpreintes.premierRangAltere(TeteChaine.INITIALE, List.of(premiere, detachee), JournalFabrique.EMPREINTE))
                .contains(2L);
    }

    @Test
    void doitDecrireLesEcartsEntreDeuxVersions() {
        // Arrange
        TreeMap<String, String> avant = new TreeMap<>(Map.of("a", "1", "b", "2", "c", "3"));
        TreeMap<String, String> apres = new TreeMap<>(Map.of("a", "1", "b", "20", "d", "4"));

        // Act
        List<Differences.Ecart> ecarts = Differences.entre(avant, apres);

        // Assert
        assertThat(ecarts).containsExactly(
                new Differences.Ecart("b", Differences.Nature.MODIFICATION, Optional.of("2"), Optional.of("20")),
                new Differences.Ecart("c", Differences.Nature.RETRAIT, Optional.of("3"), Optional.empty()),
                new Differences.Ecart("d", Differences.Nature.AJOUT, Optional.empty(), Optional.of("4")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"referentiel.catalogue", "Referentiel.catalogue.creer", "a.b.c.d", "referentiel..creer", "a1.b.c"})
    void doitRefuserUnDomaineMalForme(String code) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DomaineConfiguration(code));
    }

    @Test
    void doitRefuserUnDomaineTropLong() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DomaineConfiguration("a." + "b".repeat(120) + ".c"));
    }

    @Test
    void doitRefuserUnContenuTropVolumineux() {
        // Arrange
        Map<String, String> contenu = Map.of("valeur", "x".repeat(Modification.CONTENU_MAXIMAL));

        // Act & Assert
        assertThatExceptionOfType(ContenuTropVolumineux.class).isThrownBy(() -> JournalFabrique.modification("a.b.c", "o", contenu));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("invalides")
    void doitRefuserUneDonneeInvalide(ThrowingCallable construction) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> invalides() {
        DomaineConfiguration domaine = new DomaineConfiguration("a.b.c");
        EntreeJournalConfiguration.Chainage chainage = new EntreeJournalConfiguration.Chainage("p", "e");
        return Stream.of(
                () -> new Modification(" ", domaine, "o", new TreeMap<>()),
                () -> new Modification("a".repeat(Modification.ACTEUR_MAXIMAL + 1), domaine, "o", new TreeMap<>()),
                () -> new Modification("a", domaine, "", new TreeMap<>()),
                () -> new Modification("a", domaine, "o".repeat(Modification.OBJET_MAXIMAL + 1), new TreeMap<>()),
                () -> new TeteChaine(-1, "e"),
                () -> new EntreeJournalConfiguration(LOCATAIRE, 0, JournalFabrique.LE, CATALOGUE, 1, chainage),
                () -> new EntreeJournalConfiguration(LOCATAIRE, 1, JournalFabrique.LE, CATALOGUE, 0, chainage));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("nullites")
    void doitRefuserUneDonneeAbsente(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> nullites() {
        DomaineConfiguration domaine = new DomaineConfiguration("a.b.c");
        EntreeJournalConfiguration.Chainage chainage = new EntreeJournalConfiguration.Chainage("p", "e");
        return Stream.of(
                () -> new DomaineConfiguration(null), () -> new Modification(null, domaine, "o", new TreeMap<>()),
                () -> new Modification("a", null, "o", new TreeMap<>()), () -> new Modification("a", domaine, null, new TreeMap<>()),
                () -> new Modification("a", domaine, "o", null), () -> new TeteChaine(0, null),
                () -> new EntreeJournalConfiguration.Chainage(null, "e"), () -> new EntreeJournalConfiguration.Chainage("p", null),
                () -> new EntreeJournalConfiguration(null, 1, JournalFabrique.LE, CATALOGUE, 1, chainage),
                () -> new EntreeJournalConfiguration(LOCATAIRE, 1, null, CATALOGUE, 1, chainage),
                () -> new EntreeJournalConfiguration(LOCATAIRE, 1, JournalFabrique.LE, null, 1, chainage),
                () -> new EntreeJournalConfiguration(LOCATAIRE, 1, JournalFabrique.LE, CATALOGUE, 1, null));
    }

    @Test
    void doitPorterDesCodesStables() {
        // Act
        List<String> codes = List.of(new ContenuTropVolumineux().code(), new ExportJournalTropVolumineux().code(),
                PermissionAudit.CONFIGURATION_LIRE.code(), PermissionAudit.CONFIGURATION_EXPORTER.code());

        // Assert
        assertThat(codes).containsExactly("audit.journal.contenu-trop-volumineux", "audit.journal.export-trop-volumineux",
                "audit.configuration.lire", "audit.configuration.exporter");
    }
}
