package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DateOuverture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Date d'ouverture d'un inventaire repris (VF-64) : bornes, jour courant sans saisie, début du jour au fuseau du site. */
class DateOuvertureTest {

    private static final ZoneId QUEBEC = ZoneId.of("America/Toronto");
    private static final ZoneId WHITEHORSE = ZoneId.of("America/Whitehorse");
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 21);
    /**
     * 21 décembre, 1 h à Québec ; le 20 décembre, 23 h, à Whitehorse. Ce fuseau est à UTC−7 toute l'année : le résultat ne dépend
     * pas de la version des données de fuseaux du JDK, qui diffère d'un poste à l'autre pour Vancouver.
     */
    private static final Instant MAINTENANT = Instant.parse("2026-12-21T06:00:00Z");

    @Test
    void doitRetenirAujourdhuiSansSaisie() {
        // Act
        DateOuverture ouverture = DateOuverture.saisie(Optional.empty(), AUJOURDHUI, MAINTENANT);

        // Assert
        assertThat(ouverture.jour()).isEqualTo(AUJOURDHUI);
    }

    @ParameterizedTest
    @CsvSource({"2026-12-21", "2026-12-20", "2026-01-01"})
    void doitAdmettreAujourdhuiOuUnJourPasse(LocalDate jour) {
        // Act
        DateOuverture ouverture = DateOuverture.saisie(Optional.of(jour), AUJOURDHUI, MAINTENANT);

        // Assert
        assertThat(ouverture.jour()).isEqualTo(jour);
    }

    @Test
    void doitRefuserUneDateFutureSurSonChamp() {
        // Arrange
        Optional<LocalDate> demain = Optional.of(AUJOURDHUI.plusDays(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DateOuverture.saisie(demain, AUJOURDHUI, MAINTENANT))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("dateOuverture", "inventaire.reprise.date-ouverture.future")));
    }

    @Test
    void doitDaterDuDebutDuJourAuFuseauDuSite() {
        // Arrange
        DateOuverture ouverture = new DateOuverture(LocalDate.of(2026, 12, 18), MAINTENANT);

        // Act
        Instant auQuebec = ouverture.moment(QUEBEC);

        // Assert
        assertThat(auQuebec).isEqualTo("2026-12-18T05:00:00Z");
        assertThat(ouverture.moment(WHITEHORSE)).isEqualTo("2026-12-18T07:00:00Z");
    }

    @Test
    void doitRetenirLInstantPresentQuandLeJourNAPasCommenceAuSite() {
        // Arrange
        DateOuverture ouverture = new DateOuverture(AUJOURDHUI, MAINTENANT);

        // Act
        Instant moment = ouverture.moment(WHITEHORSE);

        // Assert
        assertThat(moment).isEqualTo(MAINTENANT);
    }

    @ParameterizedTest(name = "un mouvement du {0} : l''ouverture du 18 décembre le suit = {1}")
    @CsvSource({"2026-12-18T04:59:59Z, true", "2026-12-18T05:00:00Z, false", "2026-12-18T22:00:00Z, false", "2026-12-19T15:00:00Z, false"})
    void doitSuivreUnMouvementDUnJourAnterieurSeulement(Instant mouvement, boolean suit) {
        // Arrange
        DateOuverture ouverture = new DateOuverture(LocalDate.of(2026, 12, 18), MAINTENANT);

        // Act
        boolean resultat = ouverture.suit(mouvement, QUEBEC);

        // Assert
        assertThat(resultat).isEqualTo(suit);
    }

    @Test
    void doitAdmettreUnMouvementDuMemeJourLocalQuandLeJourNAPasCommenceAuSite() {
        // Arrange
        DateOuverture ouverture = new DateOuverture(AUJOURDHUI, MAINTENANT);

        // Act
        boolean suit = ouverture.suit(MAINTENANT.minusSeconds(3_600), WHITEHORSE);

        // Assert
        assertThat(suit).isFalse();
    }
}
