package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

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
        assertThat(new PermissionsEffectivesVue(Set.of(), Map.of()).fournisseur()).isEmpty();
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

    @Test
    void doitGarderLePrestataireRattacheAuFilDesRestrictions() {
        // Arrange
        UUID prestataire = UUID.randomUUID();
        PermissionsEffectivesVue rattachees = new PermissionsEffectivesVue(Set.of("finance.budget.lire", "identite.lire"), Map.of())
                .rattacheesAuPrestataire(prestataire);

        // Act
        PermissionsEffectivesVue restreintes = rattachees.sans(permission -> permission.startsWith("identite.")).restreintesA(Set.of(CAMP));

        // Assert
        assertThat(restreintes.rattachement()).isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(prestataire));
        assertThat(restreintes.fournisseur()).isEmpty();
        assertThat(restreintes.installationsAutorisees("finance.budget.lire")).contains(Set.of(CAMP));
    }

    @Test
    void doitTenirLeRattachementPourExclusif() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();
        PermissionsEffectivesVue rattachees = new PermissionsEffectivesVue(Set.of(), Map.of()).rattacheesAuPrestataire(UUID.randomUUID());

        // Act
        PermissionsEffectivesVue remplacees = rattachees.rattacheesAuFournisseur(fournisseur);

        // Assert
        assertThat(remplacees.rattachement()).isEqualTo(new PermissionsEffectivesVue.Rattachement.Fournisseur(fournisseur));
        assertThat(remplacees.partBudget()).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitRefuserUnRattachementNul() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PermissionsEffectivesVue(Set.of(), Map.of(), null));
    }

    @Test
    void doitRefuserUnFournisseurRattacheSansOrganisation() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PermissionsEffectivesVue.Rattachement.Fournisseur(null));
    }

    @Test
    void doitRefuserUnPrestataireRattacheSansOrganisation() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PermissionsEffectivesVue.Rattachement.Prestataire(null));
    }

    @Test
    void doitDonnerLeSiteEntierAuDonneurDOrdreSaPartAuPrestataireEtAucuneAuFournisseur() {
        // Arrange
        UUID prestataire = UUID.randomUUID();
        PermissionsEffectivesVue donneurDOrdre = new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).duDonneurDOrdre();

        // Act
        List<PartBudget> parts = Stream.of(donneurDOrdre, donneurDOrdre.rattacheesAuPrestataire(prestataire),
                donneurDOrdre.rattacheesAuFournisseur(UUID.randomUUID())).map(PermissionsEffectivesVue::partBudget).toList();

        // Assert
        assertThat(parts).containsExactly(new PartBudget.SiteEntier(), new PartBudget.DuPrestataire(prestataire), new PartBudget.Aucune());
    }

    @Test
    void doitDistinguerDeuxPrestatairesAuxMemesPermissions() {
        // Arrange
        PermissionsEffectivesVue base = new PermissionsEffectivesVue(Set.of(), Map.of("finance.budget.lire", Set.of(CAMP)));

        // Act
        boolean egales = base.rattacheesAuPrestataire(UUID.randomUUID()).equals(base.rattacheesAuPrestataire(UUID.randomUUID()));

        // Assert
        assertThat(egales).isFalse();
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetAuxPermissionsNonResolues() {
        // Act
        PartBudget part = PermissionsEffectivesVue.aucune().partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetTantQueLAppartenanceNEstPasLue() {
        // Arrange
        PermissionsEffectivesVue attribuees = new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of());

        // Act
        PartBudget part = attribuees.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitGarderLesPermissionsEnPosantLeDonneurDOrdre() {
        // Arrange
        PermissionsEffectivesVue attribuees = new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of("menu.lire", Set.of(CAMP)));

        // Act
        PermissionsEffectivesVue donneurDOrdre = attribuees.duDonneurDOrdre();

        // Assert
        assertThat(donneurDOrdre).isEqualTo(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of("menu.lire", Set.of(CAMP)),
                new PermissionsEffectivesVue.Rattachement.DonneurDOrdre()));
    }

    @Test
    void doitNeDonnerNiPermissionNiPartDuBudgetSansAppartenance() {
        // Act
        PermissionsEffectivesVue sans = PermissionsEffectivesVue.sansAppartenance();

        // Assert
        assertThat(sans).extracting(PermissionsEffectivesVue::partBudget, PermissionsEffectivesVue::toutLeTenant,
                        PermissionsEffectivesVue::parInstallation, PermissionsEffectivesVue::rattachement)
                .containsExactly(new PartBudget.Aucune(), Set.of(), Map.of(), new PermissionsEffectivesVue.Rattachement.SansAppartenance());
    }
}
