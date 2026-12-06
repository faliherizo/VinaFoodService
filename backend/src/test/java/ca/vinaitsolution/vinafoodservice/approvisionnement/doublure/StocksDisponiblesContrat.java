package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du stock disponible (VF-10, ADR 0130), exécuté contre la doublure et contre l'inventaire théorique réel : le stock du site en
 * unité principale, un théorique négatif compté pour zéro, une denrée sans mouvement absente, rien d'un autre site ni d'un autre tenant.
 */
public interface StocksDisponiblesContrat {

    StocksDisponibles stocks();

    LocataireId locataire();

    SiteId site();

    /** Deux denrées tenues du tenant, en unité principale. */
    DenreeId poulet();

    DenreeId lait();

    /** Mouvement signé de la denrée au site, en unité principale. */
    void mouvoir(SiteId site, DenreeId denree, String quantite);

    @Test
    default void doitSeDireTenu() {
        // Act
        boolean estTenu = stocks().estTenu();

        // Assert
        assertThat(estTenu).isTrue();
    }

    @Test
    default void doitRendreLeStockTheoriqueDuSite() {
        // Arrange
        mouvoir(site(), poulet(), "18");
        mouvoir(site(), poulet(), "-4.5");

        // Act
        Map<DenreeId, BigDecimal> disponibles = stocks().disponibles(locataire(), site(), Set.of(poulet(), lait()));

        // Assert
        assertThat(disponibles.get(poulet())).isEqualByComparingTo("13.5");
        assertThat(disponibles.getOrDefault(lait(), BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    default void doitCompterPourZeroUnTheoriqueNegatif() {
        // Arrange
        mouvoir(site(), lait(), "-2");

        // Act
        Map<DenreeId, BigDecimal> disponibles = stocks().disponibles(locataire(), site(), Set.of(lait()));

        // Assert
        assertThat(disponibles.getOrDefault(lait(), BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    default void doitTaireLeStockDUnAutreSiteEtDUnAutreTenant() {
        // Arrange
        mouvoir(site(), poulet(), "18");

        // Act
        Map<DenreeId, BigDecimal> ailleurs = stocks().disponibles(locataire(), new SiteId(UUID.randomUUID()), Set.of(poulet()));

        // Assert
        assertThat(ailleurs.getOrDefault(poulet(), BigDecimal.ZERO)).isEqualByComparingTo("0");
        assertThat(stocks().disponibles(new LocataireId(UUID.randomUUID()), site(), Set.of(poulet())).getOrDefault(poulet(), BigDecimal.ZERO))
                .isEqualByComparingTo("0");
    }

    @Test
    default void doitNeRienLireSansDenree() {
        // Act
        Map<DenreeId, BigDecimal> disponibles = stocks().disponibles(locataire(), site(), Set.of());

        // Assert
        assertThat(disponibles).isEmpty();
    }
}
