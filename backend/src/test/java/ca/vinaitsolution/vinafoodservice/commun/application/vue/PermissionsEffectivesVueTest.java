package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Restriction des permissions à la portée d'une organisation (ADR 0101, VF-01c). */
class PermissionsEffectivesVueTest {

    private static final UUID CAMP = UUID.randomUUID();
    private static final UUID CAFETERIA = UUID.randomUUID();
    private static final UUID AILLEURS = UUID.randomUUID();

    @Test
    void doitRamenerUnePermissionDeToutLeTenantAuxSitesDeLOrganisation() {
        // Arrange
        PermissionsEffectivesVue effectives = new PermissionsEffectivesVue(Set.of("organisation.lire"), Map.of());

        // Act
        PermissionsEffectivesVue restreintes = effectives.restreintesA(Set.of(CAMP, CAFETERIA));

        // Assert
        assertThat(restreintes.installationsAutorisees("organisation.lire")).contains(Set.of(CAMP, CAFETERIA));
        assertThat(restreintes.toutesPortees()).containsExactly("organisation.lire");
    }

    @Test
    void doitIntersecterUnePermissionLimiteeADesInstallations() {
        // Arrange
        PermissionsEffectivesVue effectives = new PermissionsEffectivesVue(Set.of(), Map.of("menu.lire", Set.of(CAMP, AILLEURS)));

        // Act
        PermissionsEffectivesVue restreintes = effectives.restreintesA(Set.of(CAMP, CAFETERIA));

        // Assert
        assertThat(restreintes.installationsAutorisees("menu.lire")).contains(Set.of(CAMP));
    }

    @Test
    void doitGarderLaPermissionDetenueSansAucunSite() {
        // Arrange
        PermissionsEffectivesVue effectives = new PermissionsEffectivesVue(Set.of("organisation.lire"), Map.of());

        // Act
        PermissionsEffectivesVue restreintes = effectives.restreintesA(Set.of());

        // Assert
        assertThat(restreintes.toutesPortees()).containsExactly("organisation.lire");
        assertThat(restreintes.installationsAutorisees("organisation.lire")).isEqualTo(Optional.of(Set.of()));
    }

    @Test
    void doitGarderLeFournisseurRattacheAuFilDesRestrictions() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();
        PermissionsEffectivesVue rattachees = new PermissionsEffectivesVue(Set.of("tarification.lire", "identite.lire"), Map.of())
                .rattacheesAuFournisseur(fournisseur);

        // Act
        PermissionsEffectivesVue restreintes = rattachees.sans(permission -> permission.startsWith("identite.")).restreintesA(Set.of());

        // Assert
        assertThat(restreintes.fournisseur()).contains(fournisseur);
        assertThat(restreintes.installationsAutorisees("tarification.lire")).contains(Set.of());
        assertThat(new PermissionsEffectivesVue(Set.of(), Map.of(), null).fournisseur()).isEmpty();
    }

    @Test
    void doitDetenirUnePermissionDeTouteOuDAucunePortee() {
        // Arrange
        PermissionsEffectivesVue effectives = new PermissionsEffectivesVue(Set.of("tarification.lire"), Map.of("tarification.charger", Set.of()));

        // Act
        boolean charger = effectives.detient("tarification.charger");

        // Assert
        assertThat(charger).isTrue();
        assertThat(effectives.detient("tarification.lire")).isTrue();
        assertThat(effectives.detient("tarification.ecrire")).isFalse();
    }
}
