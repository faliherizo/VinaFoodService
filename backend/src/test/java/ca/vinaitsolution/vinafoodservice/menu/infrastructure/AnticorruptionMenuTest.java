package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur.MetsMenuAdaptateur;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.referentiel.adaptateur.ReferencesMenuAdaptateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.doublure.CompositionsRecettesFixes;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Couches anticorruption du menu vers le bottin et les référentiels publiés (VF-08) : traduction des vues publiées. */
class AnticorruptionMenuTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID REPAS = UUID.randomUUID();
    private static final ValeurCatalogueVue DINER = new ValeurCatalogueVue(UUID.randomUUID(), REPAS, "DINER", Map.of("fr-CA", "Dîner"), 1,
            LocalDate.parse("2026-01-01"), Optional.empty(), true, false);
    private static final TypeStructureVue CAMP_ELOIGNE = new TypeStructureVue(UUID.randomUUID(), "CAMP_ELOIGNE",
            Map.of("fr-CA", "Camp éloigné"), true);
    private static final ReferenceRecetteVue SOUPE = new ReferenceRecetteVue(UUID.randomUUID(), "SOUPE", Map.of("fr-CA", "Soupe"), false);

    private final ReferencesMenuAdaptateur references = new ReferencesMenuAdaptateur(
            (locataire, role) -> ReferencesMenu.ROLE_TYPES_REPAS.equals(role) ? Optional.of(REPAS) : Optional.empty(),
            new CatalogueFixe(), (locataire, usage) -> usage == ReferencesRecette.Usage.TYPES_PLAT ? List.of(SOUPE) : List.of(),
            (locataire, usage) -> usage == UsageCatalogue.TYPES_SITE ? List.of(CAMP_ELOIGNE) : List.of());

    @Test
    void doitLireLesTypesDeRepasDuCatalogueDesigne() {
        // Act
        List<ReferenceMenuVue> types = references.valeurs(LOCATAIRE, ReferencesMenu.Usage.TYPES_REPAS);

        // Assert
        assertThat(types).containsExactly(new ReferenceMenuVue(DINER.id(), "DINER", Map.of("fr-CA", "Dîner"), true));
    }

    @Test
    void doitNeRienProposerSansCatalogueDesigne() {
        // Act
        List<ReferenceMenuVue> familles = references.valeurs(LOCATAIRE, ReferencesMenu.Usage.FAMILLES);

        // Assert
        assertThat(familles).isEmpty();
    }

    @Test
    void doitLireLesTypesDePlatDuBottinRetiresCompris() {
        // Act
        List<ReferenceMenuVue> types = references.valeurs(LOCATAIRE, ReferencesMenu.Usage.TYPES_PLAT);

        // Assert
        assertThat(types).containsExactly(new ReferenceMenuVue(SOUPE.id(), "SOUPE", Map.of("fr-CA", "Soupe"), false));
    }

    @Test
    void doitLireLesTypesDeSiteDeLaStructureDuTenant() {
        // Act
        List<ReferenceMenuVue> types = references.valeurs(LOCATAIRE, ReferencesMenu.Usage.TYPES_SITE);

        // Assert
        assertThat(types).containsExactly(new ReferenceMenuVue(CAMP_ELOIGNE.id(), "CAMP_ELOIGNE", Map.of("fr-CA", "Camp éloigné"), true));
    }

    @Test
    void doitNeLireDuBottinQueLeNomEtLeTypeDePlatDesMetsActifs() {
        // Arrange
        UUID type = UUID.randomUUID();
        CompositionRecetteVue ragout = new CompositionRecetteVue(UUID.randomUUID(), "Ragoût", type, 3, 10, List.of());
        CompositionRecetteVue soupe = new CompositionRecetteVue(UUID.randomUUID(), "Soupe", UUID.randomUUID(), 1, 10, List.of());
        MetsMenuAdaptateur mets = new MetsMenuAdaptateur(new CompositionsRecettesFixes(List.of(ragout, soupe)));

        // Act
        Page<MetsVue> page = mets.mets(LOCATAIRE, Optional.of(new TypePlatId(type)), new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).containsExactly(new MetsVue(ragout.id(), "Ragoût", type));
    }

    @Test
    void doitLireLesMetsActifsDemandesParLeursIdentifiants() {
        // Arrange
        CompositionRecetteVue ragout = new CompositionRecetteVue(UUID.randomUUID(), "Ragoût", UUID.randomUUID(), 3, 10, List.of());
        CompositionsRecettesFixes bottin = new CompositionsRecettesFixes(List.of(ragout));
        MetsMenuAdaptateur mets = new MetsMenuAdaptateur(bottin);
        RecetteId retire = new RecetteId(UUID.randomUUID());

        // Act
        Map<RecetteId, MetsVue> actifs = mets.actifs(LOCATAIRE, Set.of(new RecetteId(ragout.id()), retire));

        // Assert
        assertThat(actifs).containsExactly(Map.entry(new RecetteId(ragout.id()), new MetsVue(ragout.id(), "Ragoût", ragout.typePlatId())));
        assertThat(bottin.lecturesParIdentifiants()).containsExactly(Set.of(ragout.id(), retire.valeur()));
    }

    @Test
    void doitNeRienLireSansMetsDemande() {
        // Arrange
        CompositionsRecettesFixes bottin = new CompositionsRecettesFixes(List.of());

        // Act
        Map<RecetteId, MetsVue> actifs = new MetsMenuAdaptateur(bottin).actifs(LOCATAIRE, Set.of());

        // Assert
        assertThat(actifs).isEmpty();
        assertThat(bottin.lecturesParIdentifiants()).isEmpty();
    }

    /** Catalogue des types de repas désigné ; tout autre catalogue est vide. */
    private static final class CatalogueFixe implements ValeursCatalogue {

        @Override
        public List<CatalogueVue> catalogues(LocataireId locataire) {
            return List.of();
        }

        @Override
        public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
            return Optional.empty();
        }

        @Override
        public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
            return REPAS.toString().equals(catalogueId) ? List.of(DINER) : List.of();
        }

        @Override
        public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource, String codeSource) {
            return Optional.empty();
        }
    }
}
