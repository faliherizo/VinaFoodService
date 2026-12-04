package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port d'écriture des listes de prix, exécuté contre la doublure et contre PostgreSQL (LSP) : une liste se relit telle
 * qu'enregistrée, dans son tenant seulement, et un examen s'enregistre sur la version lue.
 */
public interface ListePrixRepositoryContrat {

    ListePrixRepository listes();

    /** Liste en examen enregistrée : une ligne appliquée, deux en quarantaine (numéros 2 et 3). */
    static ListePrix enExamen(ListePrixRepository depot) {
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(1, "DN-1", "4.5"),
                TarificationFabrique.enQuarantaine(2, "DN-2"), TarificationFabrique.enQuarantaine(3, "DN-3"));
        depot.ajouter(liste);
        return liste;
    }

    @Test
    default void doitRelireUneListeEnExamenIdentique() {
        // Arrange
        ListePrix liste = enExamen(listes());

        // Act
        Optional<ListePrix> relue = listes().charger(liste.entete().locataire(), liste.entete().id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(liste);
    }

    @Test
    default void doitRelireUneListeRejeteeAvecSesLignesEnErreur() {
        // Arrange
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(1, "DN-1", "4.5"),
                TarificationFabrique.erronee(2), TarificationFabrique.erronee(3));
        listes().ajouter(liste);

        // Act
        Optional<ListePrix> relue = listes().charger(liste.entete().locataire(), liste.entete().id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(liste);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        ListePrix liste = enExamen(listes());

        // Act
        Optional<ListePrix> relue = listes().charger(TarificationFabrique.locataire(), liste.entete().id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitNeRienRelireDUneListeInconnue() {
        // Arrange
        LocataireId locataire = enExamen(listes()).entete().locataire();

        // Act
        Optional<ListePrix> relue = listes().charger(locataire, new ListePrixId(UUID.randomUUID()));

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitRelireUneLigneAccepteeEtLaVersionSuivante() {
        // Arrange
        ListePrix liste = enExamen(listes());
        ListePrix examinee = liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(liste));

        // Act
        listes().mettreAJour(examinee, VersionAgregat.INITIALE);

        // Assert
        assertThat(listes().charger(liste.entete().locataire(), liste.entete().id())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(examinee);
    }

    @Test
    default void doitRelireUneLigneRejeteeAvecSonMotif() {
        // Arrange
        ListePrix liste = enExamen(listes());
        ListePrix examinee = liste.examiner(3, Optional.of(new MotifRejet("Prix non négocié")), TarificationFabrique.surVersion(liste));

        // Act
        listes().mettreAJour(examinee, VersionAgregat.INITIALE);

        // Assert
        assertThat(listes().charger(liste.entete().locataire(), liste.entete().id())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(examinee);
    }

    @Test
    default void doitEnregistrerDeuxExamensSuccessifs() {
        // Arrange
        ListePrix liste = enExamen(listes());
        ListePrix premier = liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(liste));
        listes().mettreAJour(premier, VersionAgregat.INITIALE);
        ListePrix second = premier.examiner(3, Optional.of(new MotifRejet("Hors contrat")), TarificationFabrique.surVersion(premier));

        // Act
        listes().mettreAJour(second, new VersionAgregat(1));

        // Assert
        assertThat(listes().charger(liste.entete().locataire(), liste.entete().id())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(second);
    }

    @Test
    default void doitRefuserUneMiseAJourPartieDUneVersionDepassee() {
        // Arrange
        ListePrix liste = enExamen(listes());
        listes().mettreAJour(liste.examiner(2, Optional.empty(), TarificationFabrique.surVersion(liste)), VersionAgregat.INITIALE);
        ListePrix concurrente = liste.examiner(3, Optional.empty(), TarificationFabrique.surVersion(liste));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> listes().mettreAJour(concurrente, VersionAgregat.INITIALE))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.of(TarificationFabrique.AUTEUR.sujet()), TarificationFabrique.INSTANT.plusSeconds(60));
    }

    @Test
    default void doitRefuserLaMiseAJourDUneListeAbsente() {
        // Arrange
        ListePrix absente = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.enQuarantaine(1, "DN-1"));
        ListePrix examinee = absente.examiner(1, Optional.empty(), TarificationFabrique.surVersion(absente));

        // Act & Assert
        assertThatExceptionOfType(ListePrixIntrouvable.class).isThrownBy(() -> listes().mettreAJour(examinee, VersionAgregat.INITIALE));
    }
}
