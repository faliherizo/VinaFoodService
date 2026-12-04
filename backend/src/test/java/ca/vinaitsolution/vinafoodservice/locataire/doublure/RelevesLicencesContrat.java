package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Decompte;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.JourReleve;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des ports des relevés des licences (écriture et lecture), exécuté contre la doublure et contre PostgreSQL (LSP) : ajout seul
 * et idempotent par jour, isolement par tenant, plus récents d'abord, bornes incluses, pagination.
 */
public interface RelevesLicencesContrat {

    LocalDate LE_1ER_MARS = LocalDate.parse("2026-03-01");
    Instant INSTANT = Instant.parse("2026-03-01T05:05:00Z");

    ReleveLicencesRepository releves();

    ReleveLicencesLecture lecture();

    /** Un tenant inscrit au registre (clé étrangère du relevé en base). */
    LocataireId tenantInscrit();

    static ReleveLicences releve(LocataireId locataire, int decalage, long utilisateurs) {
        return new ReleveLicences(locataire, new JourReleve(LE_1ER_MARS.plusDays(decalage), INSTANT.plusSeconds(86_400L * decalage)),
                new Decompte(utilisateurs), new Decompte(2));
    }

    /** Cinq relevés consécutifs à partir du 1er mars. */
    private void cinqJours(LocataireId locataire) {
        IntStream.range(0, 5).forEach(jour -> releves().ajouter(releve(locataire, jour, 10L + jour)));
    }

    private Page<ReleveLicencesVue> tout(LocataireId locataire) {
        return lecture().releves(locataire, IntervalleReleves.saisi(null, null), new Pagination(1, 20));
    }

    @Test
    default void doitRelireLeReleveAjoute() {
        // Arrange
        LocataireId locataire = tenantInscrit();

        // Act
        boolean ajoute = releves().ajouter(releve(locataire, 0, 12));

        // Assert
        assertThat(ajoute).isTrue();
        assertThat(tout(locataire).elements()).containsExactly(new ReleveLicencesVue(LE_1ER_MARS, 12, 2, INSTANT));
    }

    @Test
    default void doitGarderLePremierReleveDuJour() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        releves().ajouter(releve(locataire, 0, 12));

        // Act
        boolean ajoute = releves().ajouter(releve(locataire, 0, 99));

        // Assert
        assertThat(ajoute).isFalse();
        assertThat(tout(locataire).elements()).extracting(ReleveLicencesVue::utilisateursActifs).containsExactly(12L);
    }

    @Test
    default void doitTaireLesRelevesAUnAutreTenant() {
        // Arrange
        releves().ajouter(releve(tenantInscrit(), 0, 12));

        // Act
        Page<ReleveLicencesVue> lus = tout(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus.elements()).isEmpty();
        assertThat(lus.total()).isZero();
    }

    @Test
    default void doitRendreLesPlusRecentsDAbordEntreDesBornesIncluses() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        cinqJours(locataire);

        // Act
        Page<ReleveLicencesVue> lus = lecture().releves(locataire, IntervalleReleves.saisi(LE_1ER_MARS.plusDays(1),
                LE_1ER_MARS.plusDays(3)), new Pagination(1, 20));

        // Assert
        assertThat(lus.elements()).extracting(ReleveLicencesVue::jour).containsExactly(LE_1ER_MARS.plusDays(3),
                LE_1ER_MARS.plusDays(2), LE_1ER_MARS.plusDays(1));
        assertThat(lus.total()).isEqualTo(3);
    }

    @Test
    default void doitPaginerEnComptantToutLeFiltre() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        cinqJours(locataire);

        // Act
        Page<ReleveLicencesVue> lus = lecture().releves(locataire, IntervalleReleves.saisi(LE_1ER_MARS.plusDays(1), null),
                new Pagination(2, 3));

        // Assert
        assertThat(lus.elements()).extracting(ReleveLicencesVue::jour).containsExactly(LE_1ER_MARS.plusDays(1));
        assertThat(lus).extracting(Page::total, Page::totalPages).containsExactly(4L, 2L);
    }

    @Test
    default void doitBornerParLaFinSeulement() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        releves().ajouter(releve(locataire, 0, 10));
        releves().ajouter(releve(locataire, 1, 11));

        // Act
        Page<ReleveLicencesVue> lus = lecture().releves(locataire, IntervalleReleves.saisi(null, LE_1ER_MARS), new Pagination(1, 20));

        // Assert
        assertThat(lus.elements()).extracting(ReleveLicencesVue::jour).containsExactly(LE_1ER_MARS);
    }
}
