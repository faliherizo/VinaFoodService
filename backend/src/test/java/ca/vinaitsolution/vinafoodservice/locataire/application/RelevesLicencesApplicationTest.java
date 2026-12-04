package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReleverLicencesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerRelevesLicencesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerRelevesLicencesPlateformeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RegistreLocatairesMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Relevé quotidien et lectures de l'historique des licences (ENF-16, ADR 0114) : jour du tenant, idempotence par jour, sites comptés
 * au jour du relevé, tenant inconnu, intervalle inversé.
 */
class RelevesLicencesApplicationTest {

    /** 3 mars, 0 h 30 à Montréal (fuseau des tenants de la doublure). */
    private static final Instant INSTANT = Instant.parse("2026-03-03T05:30:00Z");
    private static final LocalDate LE_3_MARS = LocalDate.parse("2026-03-03");

    private final RegistreLocatairesMemoire registre = new RegistreLocatairesMemoire();
    private final RelevesLicencesMemoire releves = new RelevesLicencesMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(INSTANT);
    private final AtomicLong utilisateursActifs = new AtomicLong(12);
    private final List<LocalDate> joursDesSites = new ArrayList<>();
    private final ReleverLicencesGestionnaire relever = new ReleverLicencesGestionnaire(registre,
            new ReleverLicencesGestionnaire.Mesures(locataire -> utilisateursActifs.get(), (locataire, jour) -> {
                joursDesSites.add(jour);
                return 3;
            }), releves, horloge);
    private final LocataireId locataire = registre.inscrire("chantier-nord", true);

    private List<ReleveLicencesVue> historique(LocataireId tenant) {
        return releves.releves(tenant, IntervalleReleves.saisi(null, null), new Pagination(1, 20)).elements();
    }

    @Test
    void doitReleverLeJourDuTenantAvecSesDecomptes() {
        // Act
        boolean ajoute = relever.traiter(new ReleverLicencesCommande(locataire));

        // Assert
        assertThat(ajoute).isTrue();
        assertThat(historique(locataire)).containsExactly(new ReleveLicencesVue(LE_3_MARS, 12, 3, INSTANT));
    }

    @Test
    void doitCompterLesSitesActifsAuJourDuTenant() {
        // Act
        relever.traiter(new ReleverLicencesCommande(locataire));

        // Assert
        assertThat(joursDesSites).containsExactly(LE_3_MARS);
    }

    @Test
    void doitGarderLePremierReleveDuJourMalgreUnSecondPassage() {
        // Arrange
        relever.traiter(new ReleverLicencesCommande(locataire));
        utilisateursActifs.set(40);
        horloge.avancer(Duration.ofHours(5));

        // Act
        boolean ajoute = relever.traiter(new ReleverLicencesCommande(locataire));

        // Assert
        assertThat(ajoute).isFalse();
        assertThat(historique(locataire)).extracting(ReleveLicencesVue::utilisateursActifs).containsExactly(12L);
    }

    @Test
    void doitAjouterLeReleveDuLendemain() {
        // Arrange
        relever.traiter(new ReleverLicencesCommande(locataire));
        horloge.avancer(Duration.ofDays(1));

        // Act
        relever.traiter(new ReleverLicencesCommande(locataire));

        // Assert
        assertThat(historique(locataire)).extracting(ReleveLicencesVue::jour).containsExactly(LE_3_MARS.plusDays(1), LE_3_MARS);
    }

    @Test
    void doitRefuserDeReleverUnTenantInconnu() {
        // Arrange
        ReleverLicencesCommande inconnu = new ReleverLicencesCommande(new LocataireId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> relever.traiter(inconnu));
    }

    @Test
    void doitListerLesRelevesDuTenantDeLaSession() {
        // Arrange
        relever.traiter(new ReleverLicencesCommande(locataire));

        // Act
        Page<ReleveLicencesVue> page = new ListerRelevesLicencesGestionnaire(releves).traiter(new ListerRelevesLicencesRequete(
                locataire, Optional.of(LE_3_MARS), Optional.of(LE_3_MARS), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(ReleveLicencesVue::jour).containsExactly(LE_3_MARS);
    }

    @Test
    void doitRefuserUnIntervalleInverse() {
        // Arrange
        ListerRelevesLicencesRequete inverse = new ListerRelevesLicencesRequete(locataire, Optional.of(LE_3_MARS),
                Optional.of(LE_3_MARS.minusDays(1)), new Pagination(1, 20));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ListerRelevesLicencesGestionnaire(releves).traiter(inverse));
    }

    @Test
    void doitListerPourLaPlateformeLesRelevesDUnTenantInscrit() {
        // Arrange
        relever.traiter(new ReleverLicencesCommande(locataire));

        // Act
        Optional<Page<ReleveLicencesVue>> page = new ListerRelevesLicencesPlateformeGestionnaire(registre, releves).traiter(
                new ListerRelevesLicencesRequete(locataire, Optional.empty(), Optional.empty(), new Pagination(1, 20)));

        // Assert
        assertThat(page).get().extracting(Page::total).isEqualTo(1L);
    }

    @Test
    void doitNeRienRendreALaPlateformePourUnTenantInconnu() {
        // Act
        Optional<Page<ReleveLicencesVue>> page = new ListerRelevesLicencesPlateformeGestionnaire(registre, releves).traiter(
                new ListerRelevesLicencesRequete(new LocataireId(UUID.randomUUID()), Optional.empty(), Optional.empty(),
                        new Pagination(1, 20)));

        // Assert
        assertThat(page).isEmpty();
    }
}
