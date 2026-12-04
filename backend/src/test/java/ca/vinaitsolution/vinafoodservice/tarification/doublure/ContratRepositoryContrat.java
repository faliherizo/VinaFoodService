package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port d'écriture des contrats d'approvisionnement, exécuté contre la doublure et contre PostgreSQL (LSP) : un contrat se
 * relit tel qu'enregistré, dans son tenant seulement, ses prix convenus dans l'ordre d'ajout ; le numéro est unique dans le tenant.
 */
public interface ContratRepositoryContrat {

    ContratRepository contrats();

    /** Contrat enregistré puis doté de deux prix convenus (« DN-3 » puis « DN-1 ») en une mise à jour : version 2. */
    static Contrat convenu(ContratRepository depot) {
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        depot.ajouter(contrat);
        Contrat premier = contrat.convenir(TarificationFabrique.prixConvenu("DN-3", "18.25"), TarificationFabrique.surVersion(contrat));
        Contrat second = premier.convenir(TarificationFabrique.prixConvenu("DN-1", "4.1234"), TarificationFabrique.surVersion(premier));
        depot.mettreAJour(second, VersionAgregat.INITIALE);
        return second;
    }

    @Test
    default void doitRelireUnContratNeufDansSonTenant() {
        // Arrange
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        contrats().ajouter(contrat);

        // Act
        Optional<Contrat> relu = contrats().charger(contrat.entete().locataire(), contrat.entete().id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(contrat);
    }

    @Test
    default void doitRelireLesPrixConvenusDansLOrdreDAjout() {
        // Arrange
        Contrat convenu = convenu(contrats());
        Contrat complete = convenu.convenir(TarificationFabrique.prixConvenu("DN-2", "7"), TarificationFabrique.surVersion(convenu));
        contrats().mettreAJour(complete, new VersionAgregat(2));

        // Act
        Optional<Contrat> relu = contrats().charger(complete.entete().locataire(), complete.entete().id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(complete);
        assertThat(relu).get().extracting(c -> c.prixConvenus().stream().map(prix -> prix.article().codeProduit()).toList())
                .isEqualTo(List.of("DN-3", "DN-1", "DN-2"));
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        Contrat contrat = convenu(contrats());

        // Act
        Optional<Contrat> relu = contrats().charger(TarificationFabrique.locataire(), contrat.entete().id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserUneMiseAJourPartieDUneVersionDepassee() {
        // Arrange
        Contrat contrat = TarificationFabrique.contrat(TarificationFabrique.locataire());
        contrats().ajouter(contrat);
        contrats().mettreAJour(contrat.convenir(TarificationFabrique.prixConvenu("DN-1", "4"), TarificationFabrique.surVersion(contrat)),
                VersionAgregat.INITIALE);
        Contrat concurrent = contrat.convenir(TarificationFabrique.prixConvenu("DN-2", "5"), TarificationFabrique.surVersion(contrat));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> contrats().mettreAJour(concurrent, VersionAgregat.INITIALE))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.of(TarificationFabrique.AUTEUR.sujet()), TarificationFabrique.INSTANT.plusSeconds(60));
    }

    @Test
    default void doitRefuserLaMiseAJourDUnContratAbsent() {
        // Arrange
        Contrat absent = TarificationFabrique.contrat(TarificationFabrique.locataire());
        Contrat modifie = absent.convenir(TarificationFabrique.prixConvenu("DN-1", "4"), TarificationFabrique.surVersion(absent));

        // Act & Assert
        assertThatExceptionOfType(ContratIntrouvable.class).isThrownBy(() -> contrats().mettreAJour(modifie, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnNumeroDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = TarificationFabrique.locataire();
        String numero = TarificationFabrique.numeroUnique();
        contrats().ajouter(TarificationFabrique.contrat(locataire, numero));
        Contrat doublon = TarificationFabrique.contrat(locataire, numero);

        // Act & Assert
        assertThatExceptionOfType(NumeroContratDejaUtilise.class).isThrownBy(() -> contrats().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeNumeroDansUnAutreTenant() {
        // Arrange
        String numero = TarificationFabrique.numeroUnique();
        contrats().ajouter(TarificationFabrique.contrat(TarificationFabrique.locataire(), numero));
        Contrat ailleurs = TarificationFabrique.contrat(TarificationFabrique.locataire(), numero);

        // Act
        contrats().ajouter(ailleurs);

        // Assert
        assertThat(contrats().charger(ailleurs.entete().locataire(), ailleurs.entete().id())).isPresent();
    }
}
