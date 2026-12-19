package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueCloture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueDepassement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AnalyseFaussee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.DonneeExclue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EcranAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.UniteSeuil;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Contrôles de cohérence de VF-39 (EF-63, ADR 0167) : dépassements, clôture, gravités, données exclues lues dans la clé. */
class ControlesAnomaliesDomaineTest {

    private static final UUID SITE = UUID.fromString("6b2e0d7c-0000-4000-8000-0000000000b1");
    private static final UUID DINER = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000d1");

    @ParameterizedTest
    @CsvSource({"100, 101, 0, 1.0", "100, 120, 10, 20.0", "0, 5, 0, 100.0", "-3, 2, 0, 100.0", "3, 4, 0, 33.3"})
    void doitMesurerUnDepassementAuDelaDeLaTolerance(String reference, String constatee, int tolerance, String ecart) {
        // Act
        Optional<BigDecimal> mesure = PolitiqueDepassement.ecart(new BigDecimal(reference), new BigDecimal(constatee), tolerance);

        // Assert
        assertThat(mesure).contains(new BigDecimal(ecart));
    }

    @ParameterizedTest
    @CsvSource({"100, 100, 0", "100, 110, 10", "100, 90, 0", "0, 0, 0", "-2, 0, 0"})
    void doitTaireUnDepassementNulOuTolere(String reference, String constatee, int tolerance) {
        // Act
        Optional<BigDecimal> mesure = PolitiqueDepassement.ecart(new BigDecimal(reference), new BigDecimal(constatee), tolerance);

        // Assert
        assertThat(mesure).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"10, 12, 10, 20.0", "10, 8, 10, 20.0"})
    void doitMesurerUnPrixHorsDeLIntervalleDansLesDeuxSens(String convenu, String recu, int tolerance, String ecart) {
        // Act
        Optional<BigDecimal> mesure = PolitiqueDepassement.ecartAbsolu(new BigDecimal(convenu), new BigDecimal(recu), tolerance);

        // Assert
        assertThat(mesure).contains(new BigDecimal(ecart));
    }

    @ParameterizedTest
    @CsvSource({"10, 11, 10", "0, 5, 10", "10, 10, 1"})
    void doitTaireUnPrixDansLIntervalleOuSansPrixConvenu(String convenu, String recu, int tolerance) {
        // Act
        Optional<BigDecimal> mesure = PolitiqueDepassement.ecartAbsolu(new BigDecimal(convenu), new BigDecimal(recu), tolerance);

        // Assert
        assertThat(mesure).isEmpty();
    }

    @Test
    void doitCloreLaPeriodeDUnJourAuDelaiApresLaFinDeSonMois() {
        // Act
        LocalDate cloture = PolitiqueCloture.cloture(LocalDate.of(2026, 11, 3), 5);

        // Assert
        assertThat(cloture).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(PolitiqueCloture.estApresCloture(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 12, 6), 5)).isTrue();
        assertThat(PolitiqueCloture.estApresCloture(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 12, 5), 5)).isFalse();
        assertThat(PolitiqueCloture.estApresCloture(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 19), 0)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"29.9, 0, AVERTISSEMENT", "30, 0, CRITIQUE", "29, 10, AVERTISSEMENT", "30, 10, CRITIQUE"})
    void doitGraduerUnDepassementSelonLaTolerance(String ecart, int tolerance, GraviteAlerte attendue) {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAnomalies.depassement(new BigDecimal(ecart), tolerance);

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @Test
    void doitAvertirDUneModificationApresCloture() {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAnomalies.apresCloture();

        // Assert
        assertThat(gravite).isEqualTo(GraviteAlerte.AVERTISSEMENT);
    }

    @Test
    void doitReglerLesNouveauxTypesEnPourcentageOuEnJoursSansFenetre() {
        // Act
        List<ReglageAnomalie> reglages = Stream.of(TypeAnomalie.PRIX_RECU_HORS_INTERVALLE, TypeAnomalie.MODIFICATION_APRES_CLOTURE)
                .map(TypeAnomalie::reglageParDefaut).toList();

        // Assert
        assertThat(reglages).extracting(ReglageAnomalie::seuil).containsExactly(10, 5);
        assertThat(TypeAnomalie.PRIX_RECU_HORS_INTERVALLE.seuil().unite()).isEqualTo(UniteSeuil.POURCENTAGE);
        assertThat(TypeAnomalie.MODIFICATION_APRES_CLOTURE.seuil().unite()).isEqualTo(UniteSeuil.JOURS);
        assertThat(TypeAnomalie.SERVI_SUPERIEUR_PRODUIT.fenetre().unite()).isEqualTo(UniteSeuil.SANS_OBJET);
        assertThat(TypeAnomalie.parNom("RECEPTION_SUPERIEURE_COMMANDE")).contains(TypeAnomalie.RECEPTION_SUPERIEURE_COMMANDE);
    }

    @Test
    void doitCorrigerPertesEtReceptionsSurLeursEcransSansLesTracerAuJournal() {
        // Act
        Optional<NatureObjetAnomalie> perte = NatureObjetAnomalie.deLaSaisie("inventaire.perte");

        // Assert
        assertThat(perte).isEmpty();
        assertThat(NatureObjetAnomalie.PERTE.ecran()).isEqualTo(EcranAnomalie.PERTES);
        assertThat(NatureObjetAnomalie.RECEPTION.ecran()).isEqualTo(EcranAnomalie.RECEPTIONS);
        assertThat(NatureObjetAnomalie.RECEPTION.faussees()).contains(AnalyseFaussee.BESOINS_COMMANDES, AnalyseFaussee.RAPPORTS_COUTS);
        assertThat(NatureObjetAnomalie.PERTE.faussees()).containsExactlyInAnyOrder(AnalyseFaussee.ECARTS_INVENTAIRE,
                AnalyseFaussee.RAPPORTS_COUTS);
        assertThat(NatureObjetAnomalie.deLaSaisie("approvisionnement.reception")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"PRESENCE, ECART_HORS_NORME", "PRODUCTION, SAISIE_INCOHERENTE"})
    void doitLireLaDonneeDuRepasDansLaCleDeLAnomalie(NatureObjetAnomalie nature, TypeAnomalie type) {
        // Arrange
        String cle = type.name() + ":" + nature.name() + ":" + SITE + "|2026-12-03|" + DINER + ":2026-12-05T15:00:00Z";

        // Act
        Optional<DonneeExclue> donnee = DonneeExclue.deLaCle(cle);

        // Assert
        assertThat(donnee).contains(new DonneeExclue(nature, SITE, LocalDate.of(2026, 12, 3), DINER));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CORRECTIONS_REPETEES:COMPTE:prise|denree:3", "SAISIE_INCOHERENTE:PRODUCTION",
        "SAISIE_INCOHERENTE:PRODUCTION:site|2026-12-03:r", "SAISIE_INCOHERENTE:PRODUCTION:pas-un-uuid|2026-12-03|x:r",
        "SAISIE_INCOHERENTE:PRESENCE:6b2e0d7c-0000-4000-8000-0000000000b1|03-12-2026|0f3c2b1a-0000-4000-8000-0000000000d1:r",
        "SAISIE_INCOHERENTE:INCONNUE:6b2e0d7c-0000-4000-8000-0000000000b1|2026-12-03|0f3c2b1a-0000-4000-8000-0000000000d1:r"})
    void doitIgnorerUneCleQuiNeVisePasLaDonneeDUnRepas(String cle) {
        // Act
        Optional<DonneeExclue> donnee = DonneeExclue.deLaCle(cle);

        // Assert
        assertThat(donnee).isEmpty();
    }

    /** Donnée exclue dont l'élément de rang donné manque. */
    private static ThrowingCallable sansElement(int rang) {
        LocalDate jour = LocalDate.of(2026, 12, 3);
        return () -> new DonneeExclue(rang == 0 ? null : NatureObjetAnomalie.PRESENCE, rang == 1 ? null : SITE, rang == 2 ? null : jour,
                rang == 3 ? null : DINER);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void doitExigerChaqueElementDUneDonneeExclue(int rang) {
        // Arrange
        ThrowingCallable creation = sansElement(rang);

        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
