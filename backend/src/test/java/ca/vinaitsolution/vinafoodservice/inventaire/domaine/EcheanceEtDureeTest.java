package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Echeance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Délai d'échéance du tenant et durées de conservation du référentiel (VF-12, EF-34, EF-44 ; ADR 0005, 0133). */
class EcheanceEtDureeTest {

    @Test
    void doitClasserUneDateLimiteSelonLeDelaiDuTenant() {
        // Arrange
        DelaiEcheance delai = new DelaiEcheance(3);

        // Act
        Optional<Echeance> hier = delai.echeance(Optional.of(JOUR.minusDays(1)), JOUR);

        // Assert
        assertThat(hier).contains(Echeance.DEPASSEE);
        assertThat(delai.echeance(Optional.of(JOUR), JOUR)).contains(Echeance.PROCHE);
        assertThat(delai.echeance(Optional.of(JOUR.plusDays(3)), JOUR)).contains(Echeance.PROCHE);
        assertThat(delai.echeance(Optional.of(JOUR.plusDays(4)), JOUR)).isEmpty();
        assertThat(delai.echeance(Optional.empty(), JOUR)).isEmpty();
        assertThat(delai.horizon(JOUR)).isEqualTo(JOUR.plusDays(3));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 91})
    void doitBornerLeDelaiDEcheanceDeUnAQuatreVingtDixJours(int jours) {
        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> new DelaiEcheance(jours));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("delaiEcheanceJours", DelaiEcheance.DELAI_INVALIDE));
        assertThat(new DelaiEcheance(1).jours()).isEqualTo(1);
        assertThat(new DelaiEcheance(90).jours()).isEqualTo(90);
    }

    @Test
    void doitLireUneDureeDeConservationDansLeCodeDuReferentiel() {
        // Act
        Optional<DureeConservation> troisMois = DureeConservation.lire("P3M");

        // Assert
        assertThat(troisMois).contains(new DureeConservation(Period.ofMonths(3)));
        assertThat(DureeConservation.lire("P14D")).isPresent();
        assertThat(DureeConservation.lire("P2Y")).isPresent();
        assertThat(DureeConservation.lire("P2Y1D")).isEmpty();
        assertThat(DureeConservation.lire("P0D")).isEmpty();
        assertThat(DureeConservation.lire("P-1M")).isEmpty();
        assertThat(DureeConservation.lire("TROIS_MOIS")).isEmpty();
    }

    @Test
    void doitRefuserUneDureeNonAdmise() {
        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> new DureeConservation(Period.ofMonths(25)));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("dureeId", DureeConservation.DUREE_INCONNUE));
    }

    @Test
    void doitAjouterLaDureeAuJourDeCongelation() {
        // Arrange
        DureeConservation unMois = new DureeConservation(Period.ofMonths(1));

        // Act
        LocalDate limite = unMois.limite(LocalDate.of(2027, 1, 31));

        // Assert
        assertThat(limite).isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void doitGarderOuRemplacerLeDelaiAvecLesParametres() {
        // Arrange
        ParametresInventaire defaut = ParametresInventaire.parDefaut(InventaireFabrique.locataire());
        Modification modification = new Modification(VersionAgregat.INITIALE, InventaireFabrique.CHEF, InventaireFabrique.LE);

        // Act
        ParametresInventaire remplaces = defaut.remplacer(new SeuilEcart(15), false, new DelaiEcheance(7), modification);

        // Assert
        assertThat(defaut.delaiEcheance()).isEqualTo(DelaiEcheance.PAR_DEFAUT);
        assertThat(remplaces.delaiEcheance().jours()).isEqualTo(7);
        assertThat(remplaces.remplacer(new SeuilEcart(20), true, new Modification(remplaces.revision().version(),
                InventaireFabrique.CHEF, InventaireFabrique.LE)).delaiEcheance().jours()).isEqualTo(7);
    }

    @Test
    void doitReconnaitreUneQuantiteStrictementPositiveDansLesBornes() {
        // Act
        boolean positive = BornesQuantite.estPositive(Optional.of(BigDecimal.ONE));

        // Assert
        assertThat(positive).isTrue();
        assertThat(BornesQuantite.estPositive(Optional.of(BigDecimal.ZERO))).isFalse();
        assertThat(BornesQuantite.estPositive(Optional.of(new BigDecimal("100000000")))).isFalse();
        assertThat(BornesQuantite.estPositive(Optional.empty())).isFalse();
    }
}
