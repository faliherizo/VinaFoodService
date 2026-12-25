package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link SitesMenu} (VF-07b, VF-90) : un site ouvert du tenant et son type ; un site inconnu n'est ni ouvert ni typé.
 * Exécuté contre la doublure et contre l'adaptateur vers le module organisation (LSP).
 */
public interface SitesMenuContrat {

    LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    UUID CAMP = UUID.randomUUID();
    UUID SANS_TYPE = UUID.randomUUID();
    TypeSiteId CAMP_ELOIGNE = new TypeSiteId(UUID.randomUUID());

    /** Sites du tenant {@link #LOCATAIRE} : {@link #CAMP} ouvert de type {@link #CAMP_ELOIGNE}, {@link #SANS_TYPE} ouvert sans type. */
    SitesMenu sites();

    @Test
    default void doitDireOuvertUnSiteOuvert() {
        // Arrange
        SiteId camp = new SiteId(CAMP);

        // Act
        boolean ouvert = sites().estOuvert(LOCATAIRE, camp);

        // Assert
        assertThat(ouvert).isTrue();
    }

    @Test
    default void doitRendreLeTypeDUnSiteOuvert() {
        // Arrange
        SiteId camp = new SiteId(CAMP);

        // Act
        Optional<TypeSiteId> type = sites().typeSite(LOCATAIRE, camp);

        // Assert
        assertThat(type).contains(CAMP_ELOIGNE);
    }

    @Test
    default void doitNeRendreAucunTypeDUnSiteSansType() {
        // Act
        Optional<TypeSiteId> type = sites().typeSite(LOCATAIRE, new SiteId(SANS_TYPE));

        // Assert
        assertThat(type).isEmpty();
    }

    @Test
    default void doitNeDirePasOuvertUnSiteInconnu() {
        // Arrange
        SiteId inconnu = new SiteId(UUID.randomUUID());

        // Act
        boolean ouvert = sites().estOuvert(LOCATAIRE, inconnu);

        // Assert
        assertThat(ouvert).isFalse();
    }

    @Test
    default void doitNeRendreAucunTypeDUnSiteInconnu() {
        // Arrange
        SiteId inconnu = new SiteId(UUID.randomUUID());

        // Act
        Optional<TypeSiteId> type = sites().typeSite(LOCATAIRE, inconnu);

        // Assert
        assertThat(type).isEmpty();
    }
}
