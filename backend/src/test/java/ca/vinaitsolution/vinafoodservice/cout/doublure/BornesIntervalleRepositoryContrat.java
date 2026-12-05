package ca.vinaitsolution.vinafoodservice.cout.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port des bornes d'intervalle, exécuté contre la doublure et contre PostgreSQL (LSP) : absentes avant le premier
 * enregistrement, relues dans leur tenant seulement, écrites sur la version lue, refus concurrent nommant l'auteur.
 */
public interface BornesIntervalleRepositoryContrat {

    Acteur AUTEUR = new Acteur("conseillere-essai");
    Instant INSTANT = Instant.parse("2026-12-04T15:00:00Z");

    BornesIntervalleRepository bornes();

    BornesLecture lecture();

    @Test
    default void doitNeRienRelireAvantLePremierEnregistrement() {
        // Act
        Optional<BornesIntervalle> relues = bornes().charger(new LocataireId(UUID.randomUUID()), new TypePlatId(UUID.randomUUID()));

        // Assert
        assertThat(relues).isEmpty();
    }

    @Test
    default void doitRelireLesPremieresBornes() {
        // Arrange
        BornesIntervalle premieres = premieres(new LocataireId(UUID.randomUUID()), "0.70");

        // Act
        bornes().enregistrer(premieres, VersionAgregat.INITIALE);

        // Assert
        assertThat(bornes().charger(premieres.locataire(), premieres.typePlat())).get().usingRecursiveComparison().isEqualTo(premieres);
    }

    @Test
    default void doitRelireLesBornesRemplaceesSurLaVersionLue() {
        // Arrange
        BornesIntervalle premieres = premieres(new LocataireId(UUID.randomUUID()), "0.70");
        bornes().enregistrer(premieres, VersionAgregat.INITIALE);
        BornesIntervalle secondes = premieres.remplacer(new Bornes(new BigDecimal("0.80"), new BigDecimal("1.40")),
                new Modification(new VersionAgregat(1), AUTEUR, INSTANT.plusSeconds(60)));

        // Act
        bornes().enregistrer(secondes, new VersionAgregat(1));

        // Assert
        assertThat(bornes().charger(premieres.locataire(), premieres.typePlat())).get().usingRecursiveComparison().isEqualTo(secondes);
    }

    @Test
    default void doitListerToutesLesBornesDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        bornes().enregistrer(premieres(locataire, "0.70"), VersionAgregat.INITIALE);
        bornes().enregistrer(premieres(locataire, "0.90"), VersionAgregat.INITIALE);
        bornes().enregistrer(premieres(new LocataireId(UUID.randomUUID()), "0.50"), VersionAgregat.INITIALE);

        // Act
        List<BornesIntervalleVue> toutes = lecture().toutes(locataire);

        // Assert
        assertThat(toutes).extracting(BornesIntervalleVue::borneBasse).map(BigDecimal::toPlainString).containsExactlyInAnyOrder("0.70", "0.90");
        assertThat(toutes).extracting(BornesIntervalleVue::typePlatId).isSorted();
        assertThat(toutes).extracting(BornesIntervalleVue::version).containsOnly(1L);
    }

    @Test
    default void doitRefuserUnSecondPremierEnregistrementEnNommantLAuteur() {
        // Arrange
        BornesIntervalle premieres = premieres(new LocataireId(UUID.randomUUID()), "0.70");
        bornes().enregistrer(premieres, VersionAgregat.INITIALE);
        BornesIntervalle concurrentes = new BornesIntervalle(premieres.locataire(), premieres.typePlat(), premieres.bornes(),
                premieres.revision());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> bornes().enregistrer(concurrentes, VersionAgregat.INITIALE))
                .extracting(ModificationConcurrente::sujetAuteur).isEqualTo(Optional.of(AUTEUR.sujet()));
    }

    @Test
    default void doitRefuserUneVersionLueSansBornesEnregistrees() {
        // Arrange
        BornesIntervalle premieres = premieres(new LocataireId(UUID.randomUUID()), "0.70");

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> bornes().enregistrer(premieres, new VersionAgregat(3)))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.empty(), Instant.EPOCH);
    }

    private static BornesIntervalle premieres(LocataireId locataire, String basse) {
        return BornesIntervalle.definir(locataire, new TypePlatId(UUID.randomUUID()), new Bornes(new BigDecimal(basse), new BigDecimal("1.20")),
                new Modification(VersionAgregat.INITIALE, AUTEUR, INSTANT.truncatedTo(ChronoUnit.MICROS)));
    }
}
