package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Decompte;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.JourReleve;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Relevé des licences (ENF-16, ADR 0114) : jour du relevé dans le fuseau du tenant, décomptes non négatifs, intervalle consulté. */
class ReleveLicencesDomaineTest {

    private static final Instant APRES_MINUIT_A_MONTREAL = Instant.parse("2026-03-03T05:30:00Z");
    private static final LocalDate LE_2_MARS = LocalDate.parse("2026-03-02");
    private static final LocalDate LE_3_MARS = LocalDate.parse("2026-03-03");

    @Test
    void doitPrendreLeJourDuTenantDansSonFuseau() {
        // Act
        JourReleve jour = JourReleve.a(APRES_MINUIT_A_MONTREAL, new FuseauHoraire("America/Toronto"));

        // Assert
        assertThat(jour).isEqualTo(new JourReleve(LE_3_MARS, APRES_MINUIT_A_MONTREAL));
    }

    @Test
    void doitPrendreLaVeillePourUnTenantPlusALOuest() {
        // Act
        JourReleve jour = JourReleve.a(APRES_MINUIT_A_MONTREAL, new FuseauHoraire("America/Vancouver"));

        // Assert
        assertThat(jour.jour()).isEqualTo(LE_2_MARS);
    }

    @Test
    void doitAdmettreUnDecompteNul() {
        // Act
        Decompte decompte = new Decompte(0);

        // Assert
        assertThat(decompte.valeur()).isZero();
    }

    @Test
    void doitRefuserUnDecompteNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Decompte(-1));
    }

    @Test
    void doitPorterLesDecomptesDuRelevePris() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ReleveLicences releve = new ReleveLicences(locataire, new JourReleve(LE_3_MARS, APRES_MINUIT_A_MONTREAL), new Decompte(12),
                new Decompte(3));

        // Assert
        assertThat(releve).extracting(ReleveLicences::locataire, ReleveLicences::utilisateursActifs, ReleveLicences::sitesActifs)
                .containsExactly(locataire, new Decompte(12), new Decompte(3));
    }

    @Test
    void doitAdmettreUnIntervalleSansBorne() {
        // Act
        IntervalleReleves intervalle = IntervalleReleves.saisi(null, null);

        // Assert
        assertThat(intervalle).isEqualTo(new IntervalleReleves(Optional.empty(), Optional.empty()));
    }

    @Test
    void doitAdmettreUnDebutSansFin() {
        // Act
        IntervalleReleves intervalle = IntervalleReleves.saisi(LE_3_MARS, null);

        // Assert
        assertThat(intervalle.du()).contains(LE_3_MARS);
    }

    @Test
    void doitAdmettreUnSeulJour() {
        // Act
        IntervalleReleves intervalle = IntervalleReleves.saisi(LE_3_MARS, LE_3_MARS);

        // Assert
        assertThat(intervalle.au()).contains(LE_3_MARS);
    }

    @Test
    void doitAdmettreUneFinSansDebut() {
        // Act
        IntervalleReleves intervalle = IntervalleReleves.saisi(null, LE_2_MARS);

        // Assert
        assertThat(intervalle.du()).isEmpty();
    }

    @Test
    void doitRefuserUnDebutApresLaFinEnNommantLeChampDu() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> IntervalleReleves.saisi(LE_3_MARS, LE_2_MARS))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("du", "licences.intervalle.inverse"));
    }
}
