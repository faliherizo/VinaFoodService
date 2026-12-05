package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.portee.adaptateur.PorteeTarificationAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Périmètre de la tarification lu dans la portée de la requête (ADR 0139). */
class PorteeTarificationAdaptateurTest {

    private static final UUID CAMP = UUID.randomUUID();
    private static final UUID FOURNISSEUR = UUID.randomUUID();

    @Test
    void doitOuvrirToutLeTenantAUnePermissionQuiYVaut() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> Optional.empty());

        // Act
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.LIRE);

        // Assert
        assertThat(perimetre).isEqualTo(new PerimetreTarification.ToutLeTenant());
    }

    @Test
    void doitOuvrirSonFournisseurAUnUtilisateurRattacheSansAucunSite() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(rattache(Set.of()));

        // Act
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.CHARGER);

        // Assert
        assertThat(perimetre).isEqualTo(new PerimetreTarification.DuFournisseur(new FournisseurId(FOURNISSEUR)));
    }

    @Test
    void doitOuvrirSesSitesAUnePermissionLimiteeADesSites() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> Optional.of(Set.of(CAMP)));

        // Act
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.LIRE);

        // Assert
        assertThat(perimetre).isEqualTo(new PerimetreTarification.DesSites(Set.of(new SiteId(CAMP))));
    }

    @Test
    void doitRefuserSansSiteNiFournisseurRattache() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> Optional.of(Set.of()));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> portee.perimetre(PermissionTarification.LIRE));
    }

    @Test
    void doitRefuserUnePermissionDetenueSansAucunSiteNiFournisseurRattache() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(new PorteeUtilisateur() {
            @Override
            public Optional<Set<UUID>> installationsAutorisees(String permission) {
                return Optional.of(Set.of());
            }

            @Override
            public boolean detient(String permission) {
                return true;
            }
        });

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> portee.perimetre(PermissionTarification.LIRE));
    }

    @Test
    void doitInterrogerLaPorteeDeLaPermissionDemandee() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> "tarification.charger".equals(permission)
                ? Optional.empty() : Optional.of(Set.of(CAMP)));

        // Act
        PerimetreTarification charger = portee.perimetre(PermissionTarification.CHARGER);

        // Assert
        assertThat(charger.estToutLeTenant()).isTrue();
    }

    @Test
    void doitLimiterAuxSitesUneAutrePermissionDuMemeUtilisateur() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(permission -> "tarification.charger".equals(permission)
                ? Optional.empty() : Optional.of(Set.of(CAMP)));

        // Act
        PerimetreTarification ecrire = portee.perimetre(PermissionTarification.ECRIRE);

        // Assert
        assertThat(ecrire.estToutLeTenant()).isFalse();
    }

    @Test
    void doitRefuserAUnFournisseurRattacheUnePermissionQuIlNeDetientPas() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(rattache(Set.of(), Set.of("tarification.lire")));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> portee.perimetre(PermissionTarification.CHARGER));
    }

    @Test
    void doitExigerToutLeTenantPourUneEcriture() {
        // Arrange
        PorteeTarificationAdaptateur portee = new PorteeTarificationAdaptateur(rattache(Set.of()));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> portee.exiger(PermissionTarification.ECRIRE));
    }

    private static PorteeUtilisateur rattache(Set<UUID> sites) {
        return rattache(sites, Set.of("tarification.lire", "tarification.charger", "tarification.ecrire"));
    }

    private static PorteeUtilisateur rattache(Set<UUID> sites, Set<String> detenues) {
        return new PorteeUtilisateur() {
            @Override
            public Optional<Set<UUID>> installationsAutorisees(String permission) {
                return Optional.of(sites);
            }

            @Override
            public boolean detient(String permission) {
                return detenues.contains(permission);
            }

            @Override
            public Optional<String> fournisseurRattache() {
                return Optional.of(FOURNISSEUR.toString());
            }
        };
    }
}
