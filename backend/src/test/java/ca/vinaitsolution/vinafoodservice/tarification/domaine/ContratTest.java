package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PlafondPrixConvenusAtteint;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PrixDejaConvenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat d'approvisionnement (VF-03, CA-9 et CA-10 ; EF-43) : sites bornés, prix convenus uniques par article et plafonnés. */
class ContratTest {

    private final Contrat.Entete entete = TarificationFabrique.enteteContrat(TarificationFabrique.locataire(), "CA-2026-014");

    @Test
    void doitNaitreALaVersionInitialeSansPrixConvenu() {
        // Arrange
        Set<SiteId> sites = sites(3);

        // Act
        Contrat contrat = Contrat.creer(entete, sites, TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT);

        // Assert
        assertThat(contrat).extracting(Contrat::entete, Contrat::sites, Contrat::prixConvenus, Contrat::revision)
                .containsExactly(entete, sites, List.of(), Revision.initiale(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT));
    }

    @Test
    void doitAdmettreDeuxCentsSites() {
        // Act
        Contrat contrat = Contrat.creer(entete, sites(200), TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT);

        // Assert
        assertThat(contrat.sites()).hasSize(200);
    }

    @Test
    void doitExigerAuMoinsUnSite() {
        // Arrange
        Set<SiteId> aucun = Set.of();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> Contrat.creer(entete, aucun, TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteIds", "tarification.contrat.sites-requis"));
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSites() {
        // Arrange
        Set<SiteId> sites = sites(201);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> Contrat.creer(entete, sites, TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteIds", "tarification.contrat.trop-de-sites"));
    }

    @Test
    void doitCopierSesSites() {
        // Arrange
        Set<SiteId> sites = new HashSet<>(sites(2));
        Contrat contrat = Contrat.creer(entete, sites, TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT);

        // Act
        sites.add(TarificationFabrique.site());

        // Assert
        assertThat(contrat.sites()).hasSize(2).isUnmodifiable();
    }

    @Test
    void doitAjouterLesPrixConvenusALaSuiteALaVersionSuivante() {
        // Arrange
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        Contrat.PrixConvenu premier = TarificationFabrique.prixConvenu("DN-3", "18.25");
        Contrat avecPremier = contrat.convenir(premier, TarificationFabrique.surVersion(contrat));
        Contrat.PrixConvenu second = TarificationFabrique.prixConvenu("DN-1", "4");

        // Act
        Contrat convenu = avecPremier.convenir(second, TarificationFabrique.surVersion(avecPremier));

        // Assert
        assertThat(convenu).extracting(Contrat::prixConvenus, c -> c.revision().version(), Contrat::entete, Contrat::sites)
                .containsExactly(List.of(premier, second), new VersionAgregat(2), contrat.entete(), contrat.sites());
    }

    @Test
    void doitRefuserDeConvenirDeuxFoisLeMemeArticle() {
        // Arrange
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        Contrat.PrixConvenu prix = TarificationFabrique.prixConvenu("DN-1", "4");
        Contrat convenu = contrat.convenir(prix, TarificationFabrique.surVersion(contrat));
        Contrat.PrixConvenu memeArticle = new Contrat.PrixConvenu(prix.article(), TarificationFabrique.montant("5"), prix.tolerance());

        // Act & Assert
        assertThatExceptionOfType(PrixDejaConvenu.class)
                .isThrownBy(() -> convenu.convenir(memeArticle, TarificationFabrique.surVersion(convenu)));
    }

    @Test
    void doitRefuserUnPrixConvenuAuDelaDeCinqCents() {
        // Arrange
        Contrat plein = avecPrixConvenus(500);

        // Act & Assert
        assertThatExceptionOfType(PlafondPrixConvenusAtteint.class)
                .isThrownBy(() -> plein.convenir(TarificationFabrique.prixConvenu("DN-X", "1"), TarificationFabrique.surVersion(plein)));
    }

    @Test
    void doitAdmettreLeCinqCentiemePrixConvenu() {
        // Arrange
        Contrat presquePlein = avecPrixConvenus(499);

        // Act
        Contrat plein = presquePlein.convenir(TarificationFabrique.prixConvenu("DN-X", "1"), TarificationFabrique.surVersion(presquePlein));

        // Assert
        assertThat(plein.prixConvenus()).hasSize(500);
    }

    @Test
    void doitRefuserUnPrixConvenuPrepareSurUneVersionDepassee() {
        // Arrange
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        Contrat.PrixConvenu prix = TarificationFabrique.prixConvenu("DN-1", "4");

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> contrat.convenir(prix, TarificationFabrique.surVersion(3)));
    }

    private static Set<SiteId> sites(int nombre) {
        return IntStream.range(0, nombre).mapToObj(i -> TarificationFabrique.site()).collect(Collectors.toSet());
    }

    private Contrat avecPrixConvenus(int nombre) {
        Contrat neuf = TarificationFabrique.contrat(TarificationFabrique.locataire());
        return new Contrat(neuf.entete(), neuf.sites(), IntStream.range(0, nombre)
                .mapToObj(i -> TarificationFabrique.prixConvenu("DN-" + i, "1")).toList(), neuf.revision());
    }
}
