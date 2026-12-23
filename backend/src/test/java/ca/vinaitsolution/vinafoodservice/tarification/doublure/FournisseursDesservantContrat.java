package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat de {@link ContratLecture#fournisseursDesservant} (VF-03b, CA-8) et de {@link ContratLecture#fournisseursParSite} (VF-81),
 * exécuté contre chaque implémentation : fournisseurs des
 * contrats dont la fin n'est pas passée au jour donné et qui desservent un des sites, dans le seul tenant demandé.
 */
public interface FournisseursDesservantContrat {

    LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 4);

    ContratLecture contrats();

    /** Inscrit un contrat de ce fournisseur, jusqu'à {@code fin}, qui dessert ce site. */
    void inscrire(LocataireId locataire, FournisseurId fournisseur, LocalDate fin, SiteId site);

    @Test
    default void doitRetenirLeFournisseurDUnContratEnCoursDuSite() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, f.site());

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(f.site()), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).containsExactly(f.fournisseur());
    }

    @Test
    default void doitRetenirLeFournisseurDUnContratAVenir() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI.plusYears(1), f.site());

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(f.site()), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).containsExactly(f.fournisseur());
    }

    @Test
    default void doitEcarterUnContratEchu() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI.minusDays(1), f.site());

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(f.site()), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).isEmpty();
    }

    @Test
    default void doitEcarterUnContratDUnAutreSite() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, new SiteId(UUID.randomUUID()));

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(f.site()), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).isEmpty();
    }

    @Test
    default void doitNeRienRetenirSansSite() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, f.site());

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).isEmpty();
    }

    @Test
    default void doitNeRienRetenirDUnAutreTenant() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, f.site());

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(new LocataireId(UUID.randomUUID()), Set.of(f.site()),
                AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).isEmpty();
    }

    @Test
    default void doitServirDeuxCentsFournisseursVisibles() {
        // Arrange
        Fixture f = new Fixture();
        inscrireFournisseurs(f, ReferentielBorne.MAXIMUM);

        // Act
        Set<FournisseurId> fournisseurs = contrats().fournisseursDesservant(f.locataire(), Set.of(f.site()), AUJOURDHUI);

        // Assert
        assertThat(fournisseurs).hasSize(ReferentielBorne.MAXIMUM);
    }

    /** VF-87 : le résultat devient une liste {@code IN} des listes de prix ; au-delà de la borne, refus plutôt que troncature. */
    @Test
    default void doitRefuserPlusDeDeuxCentsFournisseursVisibles() {
        // Arrange
        Fixture f = new Fixture();
        inscrireFournisseurs(f, ReferentielBorne.MAXIMUM + 1);
        Set<SiteId> sites = Set.of(f.site());

        // Act & Assert
        assertThatExceptionOfType(FournisseursVisiblesTropNombreux.class)
                .isThrownBy(() -> contrats().fournisseursDesservant(f.locataire(), sites, AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.code()).isEqualTo(FournisseursVisiblesTropNombreux.CODE));
    }

    @Test
    default void doitRegrouperParSiteLesFournisseursDesContratsEnCoursDeTousLesSitesDemandes() {
        // Arrange
        Fixture f = new Fixture();
        SiteId chantier = new SiteId(UUID.randomUUID());
        SiteId nonDemande = new SiteId(UUID.randomUUID());
        FournisseurId second = new FournisseurId(UUID.randomUUID());
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, f.site());
        inscrire(f.locataire(), second, AUJOURDHUI.plusYears(1), f.site());
        inscrire(f.locataire(), second, AUJOURDHUI, chantier);
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI.minusDays(1), chantier);
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, nonDemande);
        inscrire(new LocataireId(UUID.randomUUID()), f.fournisseur(), AUJOURDHUI, chantier);

        // Act
        Map<SiteId, Set<FournisseurId>> parSite = contrats().fournisseursParSite(f.locataire(),
                Set.of(f.site(), chantier, new SiteId(UUID.randomUUID())), AUJOURDHUI);

        // Assert
        assertThat(parSite).isEqualTo(Map.of(f.site(), Set.of(f.fournisseur(), second), chantier, Set.of(second)));
    }

    @Test
    default void doitNeRienRegrouperSansSite() {
        // Arrange
        Fixture f = new Fixture();
        inscrire(f.locataire(), f.fournisseur(), AUJOURDHUI, f.site());

        // Act
        Map<SiteId, Set<FournisseurId>> parSite = contrats().fournisseursParSite(f.locataire(), Set.of(), AUJOURDHUI);

        // Assert
        assertThat(parSite).isEmpty();
    }

    /** Inscrit {@code nombre} fournisseurs distincts dont un contrat en cours dessert le site de la fixture. */
    private void inscrireFournisseurs(Fixture f, int nombre) {
        IntStream.range(0, nombre).forEach(rang -> inscrire(f.locataire(), new FournisseurId(UUID.randomUUID()), AUJOURDHUI, f.site()));
    }

    /** Un tenant, un fournisseur et un site neufs. */
    record Fixture(LocataireId locataire, FournisseurId fournisseur, SiteId site) {
        Fixture() {
            this(new LocataireId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()), new SiteId(UUID.randomUUID()));
        }
    }
}
