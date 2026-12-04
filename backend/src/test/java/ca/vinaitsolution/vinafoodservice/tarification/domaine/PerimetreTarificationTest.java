package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Périmètre de la tarification (ADR 0139) : trois natures, des sites jamais vides. */
class PerimetreTarificationTest {

    @Test
    void doitNommerLaNatureDeChaquePerimetre() {
        // Arrange
        List<PerimetreTarification> perimetres = List.of(new PerimetreTarification.ToutLeTenant(),
                new PerimetreTarification.DuFournisseur(new FournisseurId(UUID.randomUUID())),
                new PerimetreTarification.DesSites(Set.of(new SiteId(UUID.randomUUID()))));

        // Act
        List<PerimetreTarification.Nature> natures = perimetres.stream().map(PerimetreTarification::nature).toList();

        // Assert
        assertThat(natures).containsExactly(PerimetreTarification.Nature.TENANT, PerimetreTarification.Nature.FOURNISSEUR,
                PerimetreTarification.Nature.SITES);
        assertThat(perimetres).extracting(PerimetreTarification::estToutLeTenant).containsExactly(true, false, false);
    }

    @Test
    void doitFigerLesSitesDuPerimetre() {
        // Arrange
        Set<SiteId> sites = new HashSet<>(Set.of(new SiteId(UUID.randomUUID())));
        PerimetreTarification.DesSites perimetre = new PerimetreTarification.DesSites(sites);

        // Act
        sites.add(new SiteId(UUID.randomUUID()));

        // Assert
        assertThat(perimetre.sites()).hasSize(1);
    }

    @Test
    void doitRefuserUnPerimetreSansSite() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new PerimetreTarification.DesSites(Set.of()));
    }

    @Test
    void doitExigerLeFournisseurRattache() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PerimetreTarification.DuFournisseur(null));
    }
}
