package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AdresseCourrielInconnue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Canal courriel des avis d'alertes (VF-59, ADR 0186) : consentement, retrait, plafond par période de 24 heures, événements. */
class CanalCourrielAvisDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Instant LE = Instant.parse("2026-12-20T15:00:00Z");
    private static final PlafondCourrielsAvis DEUX = new PlafondCourrielsAvis(2);

    @Test
    void doitNeRienEnvoyerSansConsentement() {
        // Arrange
        CanalCourrielAvis canal = nouveau();

        // Act
        Optional<LangueAvis> langue = canal.reserverEnvoi(LE, DEUX);

        // Assert
        assertThat(langue).isEmpty();
        assertThat(canal.estConsenti()).isFalse();
        assertThat(canal.etat().envois()).isEqualTo(CanalCourrielAvis.Envois.AUCUN);
    }

    @Test
    void doitConsentirAvecLaFinaliteEtLaLangue() {
        // Arrange
        CanalCourrielAvis canal = nouveau();

        // Act
        canal.consentir(LE, LangueAvis.EN_CA);

        // Assert
        assertThat(canal.estConsenti()).isTrue();
        assertThat(canal.etat().consentement()).contains(new CanalCourrielAvis.Consentement(LE, LangueAvis.EN_CA,
                "pilotage.avis-alertes.courriel.v1"));
        assertThat(canal.etat().retireLe()).isEmpty();
    }

    @Test
    void doitRetirerLeConsentementEnGardantLaDateDuRetrait() {
        // Arrange
        CanalCourrielAvis canal = consenti();

        // Act
        canal.retirer(LE.plusSeconds(60));

        // Assert
        assertThat(canal.estConsenti()).isFalse();
        assertThat(canal.etat().retireLe()).contains(LE.plusSeconds(60));
        assertThat(canal.reserverEnvoi(LE.plusSeconds(120), DEUX)).isEmpty();
    }

    @Test
    void doitIgnorerLeRetraitSansConsentement() {
        // Arrange
        CanalCourrielAvis canal = nouveau();

        // Act
        canal.retirer(LE);

        // Assert
        assertThat(canal.etat().retireLe()).isEmpty();
    }

    @Test
    void doitGarderLeDernierRetraitApresUnNouveauConsentement() {
        // Arrange
        CanalCourrielAvis canal = consenti();
        canal.retirer(LE.plusSeconds(60));

        // Act
        canal.consentir(LE.plusSeconds(120), LangueAvis.FR_CA);

        // Assert
        assertThat(canal.estConsenti()).isTrue();
        assertThat(canal.etat().retireLe()).contains(LE.plusSeconds(60));
    }

    @Test
    void doitReserverJusquAuPlafondPuisRefuser() {
        // Arrange
        CanalCourrielAvis canal = consenti();

        // Act
        List<Optional<LangueAvis>> reservations = Stream.of(LE, LE.plusSeconds(900), LE.plusSeconds(1800))
                .map(le -> canal.reserverEnvoi(le, DEUX)).toList();

        // Assert
        assertThat(reservations).containsExactly(Optional.of(LangueAvis.EN_CA), Optional.of(LangueAvis.EN_CA), Optional.empty());
        assertThat(canal.etat().envois()).isEqualTo(new CanalCourrielAvis.Envois(Optional.of(LE), 2));
    }

    @Test
    void doitOuvrirUneNouvellePeriodeVingtQuatreHeuresApresLaPremiere() {
        // Arrange
        CanalCourrielAvis canal = consenti();
        canal.reserverEnvoi(LE, DEUX);
        canal.reserverEnvoi(LE.plusSeconds(60), DEUX);
        Instant echeance = LE.plus(CanalCourrielAvis.FENETRE);

        // Act
        List<Optional<LangueAvis>> reservations = Stream.of(echeance.minusSeconds(1), echeance)
                .map(le -> canal.reserverEnvoi(le, DEUX)).toList();

        // Assert
        assertThat(reservations).containsExactly(Optional.empty(), Optional.of(LangueAvis.EN_CA));
        assertThat(canal.etat().envois()).isEqualTo(new CanalCourrielAvis.Envois(Optional.of(echeance), 1));
    }

    @Test
    void doitRefuserUnNombreDEnvoisNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CanalCourrielAvis.Envois(Optional.empty(), -1));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("constructionsIncompletes")
    void doitRefuserUnEtatOuUnEvenementIncomplet(String cas, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().as(cas).isThrownBy(construction);
    }

    static Stream<Arguments> constructionsIncompletes() {
        return Stream.of(
                Arguments.of("envois sans début", (ThrowingCallable) () -> new CanalCourrielAvis.Envois(null, 0)),
                Arguments.of("état sans consentement", (ThrowingCallable) () -> new CanalCourrielAvis.Etat(null, Optional.empty(),
                        CanalCourrielAvis.Envois.AUCUN)),
                Arguments.of("état sans retrait", (ThrowingCallable) () -> new CanalCourrielAvis.Etat(Optional.empty(), null,
                        CanalCourrielAvis.Envois.AUCUN)),
                Arguments.of("état sans envois", (ThrowingCallable) () -> new CanalCourrielAvis.Etat(Optional.empty(), Optional.empty(), null)),
                Arguments.of("consentement sans date", (ThrowingCallable) () -> new CanalCourrielAvis.Consentement(null, LangueAvis.FR_CA, "f")),
                Arguments.of("consentement sans langue", (ThrowingCallable) () -> new CanalCourrielAvis.Consentement(LE, null, "f")),
                Arguments.of("consentement sans finalité", (ThrowingCallable) () -> new CanalCourrielAvis.Consentement(LE, LangueAvis.FR_CA,
                        null)),
                Arguments.of("canal sans identifiant", (ThrowingCallable) () -> CanalCourrielAvis.applicationSeulement(null, LOCATAIRE, "chef")),
                Arguments.of("canal sans tenant", (ThrowingCallable) () -> CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), null,
                        "chef")),
                Arguments.of("canal sans destinataire", (ThrowingCallable) () -> CanalCourrielAvis.applicationSeulement(UUID.randomUUID(),
                        LOCATAIRE, null)),
                Arguments.of("canal sans état", (ThrowingCallable) () -> new CanalCourrielAvis(UUID.randomUUID(), LOCATAIRE, "chef", null)),
                Arguments.of("émission sans tenant", (ThrowingCallable) () -> new AvisAlertesEmis(null, Set.of())),
                Arguments.of("demande sans tenant", (ThrowingCallable) () -> new CourrielsAvisDemandes(null, List.of())),
                Arguments.of("envoi sans adresse", (ThrowingCallable) () -> new CourrielsAvisDemandes.Envoi(null, "fr-CA")),
                Arguments.of("envoi sans langue", (ThrowingCallable) () -> new CourrielsAvisDemandes.Envoi("chef@exemple.ca", null)));
    }

    @Test
    void doitExposerSonIdentite() {
        // Arrange
        UUID id = UUID.randomUUID();

        // Act
        CanalCourrielAvis canal = CanalCourrielAvis.applicationSeulement(id, LOCATAIRE, "chef");

        // Assert
        assertThat(canal.id()).isEqualTo(id);
        assertThat(canal.locataire()).isEqualTo(LOCATAIRE);
        assertThat(canal.destinataire()).isEqualTo("chef");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 25, -1})
    void doitBornerLePlafond(int parJour) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PlafondCourrielsAvis(parJour))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("plafondQuotidien",
                        "pilotage.avis.courriel.plafond-hors-bornes")));
    }

    @Test
    void doitAdmettreLesBornesDuPlafondEtLeDefaut() {
        // Act
        List<Integer> plafonds = Stream.of(new PlafondCourrielsAvis(1), new PlafondCourrielsAvis(24), PlafondCourrielsAvis.parDefaut())
                .map(PlafondCourrielsAvis::parJour).toList();

        // Assert
        assertThat(plafonds).containsExactly(PlafondCourrielsAvis.MINIMUM, PlafondCourrielsAvis.MAXIMUM, 4);
    }

    @Test
    void doitReconnaitreLesLanguesDeLaPlateforme() {
        // Act
        List<Optional<LangueAvis>> langues = Stream.of("en-CA", "fr-CA", "fr").map(LangueAvis::parEtiquette).toList();

        // Assert
        assertThat(langues).containsExactly(Optional.of(LangueAvis.EN_CA), Optional.of(LangueAvis.FR_CA), Optional.empty());
        assertThat(LangueAvis.DEFAUT.etiquette()).isEqualTo("fr-CA");
    }

    @Test
    void doitCopierLesDestinatairesDeLEmission() {
        // Arrange
        Set<String> destinataires = new HashSet<>(Set.of("chef"));
        AvisAlertesEmis emis = new AvisAlertesEmis(LOCATAIRE, destinataires);

        // Act
        destinataires.add("gerant");

        // Assert
        assertThat(emis.destinataires()).containsExactly("chef");
    }

    @Test
    void doitTaireLAdresseDansLaTraceDesCourrielsDemandes() {
        // Arrange
        CourrielsAvisDemandes demandes = new CourrielsAvisDemandes(LOCATAIRE, List.of(new CourrielsAvisDemandes.Envoi("chef@exemple.ca",
                "fr-CA")));

        // Act
        String trace = demandes.toString();

        // Assert
        assertThat(trace).doesNotContain("chef@exemple.ca").contains("fr-CA");
        assertThat(demandes.envois().getFirst().adresse()).isEqualTo("chef@exemple.ca");
    }

    @Test
    void doitRefuserSansAdresseNominative() {
        // Act
        AdresseCourrielInconnue refus = new AdresseCourrielInconnue();

        // Assert
        assertThat(refus.code()).isEqualTo("pilotage.avis.courriel.adresse-inconnue");
    }

    private static CanalCourrielAvis nouveau() {
        return CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), LOCATAIRE, "chef");
    }

    private static CanalCourrielAvis consenti() {
        CanalCourrielAvis canal = nouveau();
        canal.consentir(LE.minusSeconds(3600), LangueAvis.EN_CA);
        return canal;
    }
}
