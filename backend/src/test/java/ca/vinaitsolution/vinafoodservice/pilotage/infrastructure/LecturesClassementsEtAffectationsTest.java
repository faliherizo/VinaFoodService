package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationPrestataireVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur.PrestatairesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.referentiel.adaptateur.ClassementsPertesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Couches anticorruption du pilotage vers le référentiel et l'organisation (VF-98) : libellés des causes et des catégories de pertes
 * des catalogues désignés pour les rôles publiés par la production ; affectations datées des prestataires.
 */
class LecturesClassementsEtAffectationsTest {

    private static final LocalDate SEIZE = LocalDate.of(2026, 10, 16);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID causes = UUID.randomUUID();
    private final UUID categories = UUID.randomUUID();
    private final UUID refus = UUID.randomUUID();
    private final UUID retours = UUID.randomUUID();
    private final List<String> rolesLus = new ArrayList<>();

    @Test
    void doitLireLesLibellesDesCausesEtDesCategoriesDesCataloguesDesignes() {
        // Arrange
        ClassementsPertesPilotageAdaptateur adaptateur = new ClassementsPertesPilotageAdaptateur((tenant, role) -> {
            rolesLus.add(role);
            return Optional.of(ProductionPubliee.ROLE_CAUSES_PERTE.equals(role) ? causes : categories);
        }, new Valeurs());

        // Act
        List<Map<UUID, String>> libelles = List.of(adaptateur.causes(locataire, "en-CA"), adaptateur.categories(locataire, "de-DE"));

        // Assert
        assertThat(libelles).containsExactly(Map.of(refus, "Users refused"), Map.of(retours, "Retours de cabarets"));
        assertThat(rolesLus).containsExactly("production.causes-perte", "production.categories-perte");
    }

    @Test
    void doitNeRienRendreSansCatalogueDesigne() {
        // Arrange
        ClassementsPertesPilotageAdaptateur adaptateur = new ClassementsPertesPilotageAdaptateur((tenant, role) -> Optional.empty(),
                new Valeurs());

        // Act
        List<Map<UUID, String>> libelles = List.of(adaptateur.causes(locataire, "fr-CA"), adaptateur.categories(locataire, "fr-CA"));

        // Assert
        assertThat(libelles).containsExactly(Map.of(), Map.of());
    }

    @Test
    void doitRendreLesAffectationsDateesDeLIntervalle() {
        // Arrange
        UUID camp = UUID.randomUUID();
        UUID boreal = UUID.randomUUID();
        List<LocalDate> demande = new ArrayList<>();
        PrestatairesPilotageAdaptateur adaptateur = new PrestatairesPilotageAdaptateur(new PrestatairesSites() {
            @Override
            public List<PrestataireSiteVue> prestataires(LocataireId tenant, LocalDate jour) {
                throw new UnsupportedOperationException("le pilotage lit les affectations datées");
            }

            @Override
            public List<AffectationPrestataireVue> affectations(LocataireId tenant, LocalDate du, LocalDate au) {
                demande.addAll(List.of(du, au));
                return List.of(new AffectationPrestataireVue(camp, boreal, "Services Boréal", SEIZE, Optional.of(SEIZE.plusDays(10))));
            }
        });

        // Act
        List<AffectationPilotageVue> affectations = adaptateur.affectations(locataire, SEIZE.minusDays(15), SEIZE.plusDays(15));

        // Assert
        assertThat(affectations).containsExactly(new AffectationPilotageVue(camp, boreal, "Services Boréal", SEIZE,
                Optional.of(SEIZE.plusDays(10))));
        assertThat(demande).containsExactly(SEIZE.minusDays(15), SEIZE.plusDays(15));
    }

    /** Valeurs des deux catalogues : une cause traduite, une catégorie en fr-CA seulement. */
    private final class Valeurs implements ValeursCatalogue {

        @Override
        public List<CatalogueVue> catalogues(LocataireId tenant) {
            return List.of();
        }

        @Override
        public Optional<CatalogueVue> catalogue(LocataireId tenant, String catalogueId) {
            return Optional.empty();
        }

        @Override
        public List<ValeurCatalogueVue> valeurs(LocataireId tenant, String catalogueId) {
            return catalogueId.equals(causes.toString())
                    ? List.of(valeur(refus, causes, "REFUS_USAGERS", Map.of("fr-CA", "Refus des usagers", "en-CA", "Users refused")))
                    : List.of(valeur(retours, categories, "RETOURS_CABARETS", Map.of("fr-CA", "Retours de cabarets")));
        }

        @Override
        public Optional<ValeurCatalogueVue> resoudre(LocataireId tenant, String catalogueId, String systemeSource, String codeSource) {
            return Optional.empty();
        }

        private static ValeurCatalogueVue valeur(UUID id, UUID catalogue, String code, Map<String, String> libelles) {
            return new ValeurCatalogueVue(id, catalogue, code, libelles, 1, LocalDate.of(2026, 1, 1), Optional.empty(), true, false);
        }
    }
}
