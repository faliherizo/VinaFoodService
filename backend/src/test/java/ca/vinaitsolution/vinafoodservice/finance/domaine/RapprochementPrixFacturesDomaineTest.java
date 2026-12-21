package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs du rapprochement des prix facturés publié aux autres modules (VF-60) : période des factures, prix de référence et contrat. */
class RapprochementPrixFacturesDomaineTest {

    private static final LocalDate DU = LocalDate.of(2026, 12, 1);
    private static final LocalDate AU = LocalDate.of(2026, 12, 14);
    private final SiteId camp = new SiteId(UUID.randomUUID());

    @Test
    void doitRetenirUneFactureDeLaPeriodeBornesIncluses() {
        // Arrange
        FiltrePeriodeFactures filtre = new FiltrePeriodeFactures(DU, AU, Set.of(camp), 10);

        // Act
        boolean[] retenues = {filtre.retient(DU, camp), filtre.retient(AU, camp), filtre.retient(DU.minusDays(1), camp),
                filtre.retient(AU.plusDays(1), camp), filtre.retient(DU, new SiteId(UUID.randomUUID()))};

        // Assert
        assertThat(retenues).containsExactly(true, true, false, false, false);
    }

    @Test
    void doitFigerLesSitesDuFiltre() {
        // Arrange
        Set<SiteId> sites = new HashSet<>(Set.of(camp));
        FiltrePeriodeFactures filtre = new FiltrePeriodeFactures(DU, DU, sites, 1);

        // Act
        sites.clear();

        // Assert
        assertThat(filtre.sites()).containsExactly(camp);
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FiltrePeriodeFactures(AU, DU, Set.of(camp), 10))
                .withMessageContaining("période inversée");
    }

    @Test
    void doitRefuserUneLimiteNulle() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FiltrePeriodeFactures(DU, AU, Set.of(camp), 0))
                .withMessageContaining("limite");
    }

    @Test
    void doitNommerLeContratDUnPrixConvenuEtTaireCeluiDUnPrixDeListe() {
        // Arrange
        PrixReference convenu = new PrixReference(new BigDecimal("88"), SourcePrixConvenu.CONTRAT, Optional.of(new BigDecimal("2")),
                Optional.of("CA-2026-014"));

        // Act
        PrixReference liste = new PrixReference(new BigDecimal("21.40"), SourcePrixConvenu.LISTE_PRIX, Optional.empty());

        // Assert
        assertThat(convenu.estConvenu()).isTrue();
        assertThat(convenu.accord()).contains("CA-2026-014");
        assertThat(liste.estConvenu()).isFalse();
        assertThat(liste.accord()).isEmpty();
    }
}
