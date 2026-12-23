package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Journal des consultations sensibles contre PostgreSQL (VF-66) : ajout seul, relu à l'identique, filtres par acteur et par jours
 * du fuseau de l'horloge, du plus récent au plus ancien, isolé par tenant ; page en deux requêtes. Depuis VF-76 (ADR 0196), plus
 * aucune consultation n'est consignée : le journal historique reste lisible.
 */
class ConsultationsPostgresTest extends IntegrationPostgres {

    @Autowired
    private ConsultationLecture lecture;

    @Autowired
    private Clock horloge;

    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;
    private static final String DEMASQUAGE = "DEMASQUAGE_IDENTIFIANT";
    private static final String EXPORT = "EXPORT_NOMINATIF";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitRelireUneConsultationTelleQueConsigneeAvecEtSansMotif() {
        // Arrange
        ConsultationVue avecMotif = consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(), midi(10),
                Optional.of("vérification de paie")));
        ConsultationVue sansMotif = consigner("alice", detail(EXPORT, UUID.randomUUID(), midi(11),
                Optional.empty()));

        // Act
        Page<ConsultationVue> page = lecture.lister(locataire, tous(), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).containsExactly(sansMotif, avecMotif);
    }

    @Test
    void doitFiltrerParActeurEtParJoursInclusDuFuseauDeLHorloge() {
        // Arrange
        List<ConsultationVue> bornes = consultationsAutourDesBornes();

        // Act
        Page<ConsultationVue> page = lecture.lister(locataire, new CriteresConsultations(Optional.of("alice"), Optional.of(jour(10)),
                Optional.of(jour(12))), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(ConsultationVue::id).containsExactly(bornes.get(1).id(),
                bornes.get(0).id());
        assertThat(page.total()).isEqualTo(2);
    }

    static Stream<Arguments> bornesSeules() {
        return Stream.of(Arguments.of(Optional.of(jour(12)), Optional.empty(), 2), Arguments.of(Optional.empty(), Optional.of(jour(9)), 1));
    }

    @ParameterizedTest
    @MethodSource("bornesSeules")
    void doitFiltrerParUneSeuleBorneDeJours(Optional<LocalDate> depuis, Optional<LocalDate> jusqua, int attendues) {
        // Arrange
        consultationsAutourDesBornes();

        // Act
        Page<ConsultationVue> page = lecture.lister(locataire, new CriteresConsultations(Optional.empty(), depuis, jusqua),
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(attendues);
    }

    @Test
    void doitPaginerSansDoublonNiOubliAInstantsEgaux() {
        // Arrange
        List<UUID> attendus = troisAuMemeInstant();
        Page<ConsultationVue> premiere = lecture.lister(locataire, tous(), new Pagination(1, 2));

        // Act
        Page<ConsultationVue> seconde = lecture.lister(locataire, tous(), new Pagination(2, 2));

        // Assert
        assertThat(premiere.total()).isEqualTo(3);
        assertThat(seconde.elements()).hasSize(1);
        assertThat(List.of(premiere.elements().get(0).id(), premiere.elements().get(1).id(), seconde.elements().get(0).id()))
                .containsExactlyInAnyOrderElementsOf(attendus);
    }

    @Test
    void doitLireUnePageEnDeuxRequetes() {
        // Arrange
        troisAuMemeInstant();
        mesures.clear();

        // Act
        lecture.lister(locataire, tous(), new Pagination(1, 2));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitTaireLesConsultationsDUnAutreTenant() {
        // Arrange
        consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(), midi(10), Optional.empty()));

        // Act
        Page<ConsultationVue> autre = lecture.lister(new LocataireId(UUID.randomUUID()), tous(), new Pagination(1, 20));

        // Assert
        assertThat(autre.total()).isZero();
        assertThat(autre.elements()).isEmpty();
    }

    @Test
    void doitRefuserAuRoleApplicatifDeModifierOuSupprimerLeJournal() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'audit.consultation_sensible', 'UPDATE')
                            OR has_table_privilege(:role, 'audit.consultation_sensible', 'DELETE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    /**
     * Ligne posée par le propriétaire : l'application ne consigne plus de consultation depuis VF-76 (ADR 0196), le journal reste
     * lisible pour l'historique et le dossier de preuves.
     */
    private ConsultationVue consigner(String acteur, Detail detail) {
        ConsultationVue ligne = new ConsultationVue(UUID.randomUUID(), acteur, detail.nature(), detail.personne(), UUID.randomUUID(),
                detail.motif(), detail.horodatage());
        proprietaire().sql("""
                        INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, motif, horodatage)
                        VALUES (:locataire, :id, :acteur, :nature, :personne, :element, :motif, :horodatage)""")
                .param("locataire", locataire.valeur()).param("id", ligne.id()).param("acteur", acteur).param("nature", ligne.nature())
                .param("personne", ligne.personne()).param("element", ligne.element()).param("motif", ligne.motif().orElse(null))
                .param("horodatage", Timestamp.from(ligne.horodatage())).update();
        return ligne;
    }

    private record Detail(String nature, UUID personne, Instant horodatage, Optional<String> motif) {
    }

    private static Detail detail(String nature, UUID personne, Instant moment, Optional<String> motif) {
        return new Detail(nature, personne, moment, motif);
    }

    /** Alice le 9 à midi, au tout début du 10, à la toute fin du 12 et au début du 13 ; Bob le 11. Rend les deux bornes incluses. */
    private List<ConsultationVue> consultationsAutourDesBornes() {
        consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(), midi(9), Optional.empty()));
        ConsultationVue debut = consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(),
                jour(10).atStartOfDay(horloge.getZone()).toInstant(), Optional.empty()));
        ConsultationVue fin = consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(),
                jour(12).plusDays(1).atStartOfDay(horloge.getZone()).toInstant().minusMillis(1), Optional.empty()));
        consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(),
                jour(13).atStartOfDay(horloge.getZone()).toInstant(), Optional.empty()));
        consigner("bob", detail(DEMASQUAGE, UUID.randomUUID(), midi(11), Optional.empty()));
        return List.of(debut, fin);
    }

    private List<UUID> troisAuMemeInstant() {
        return Stream.generate(() -> consigner("alice", detail(DEMASQUAGE, UUID.randomUUID(), midi(10),
                Optional.empty()))).limit(3).map(ConsultationVue::id).toList();
    }

    private static CriteresConsultations tous() {
        return new CriteresConsultations(Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static LocalDate jour(int jour) {
        return LocalDate.of(2026, 11, jour);
    }

    private Instant midi(int jour) {
        return jour(jour).atTime(12, 0).atZone(horloge.getZone()).toInstant();
    }
}
