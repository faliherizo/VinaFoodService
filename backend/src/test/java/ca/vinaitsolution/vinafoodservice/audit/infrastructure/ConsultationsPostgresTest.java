package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ActiviteConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.ConsultationSensible;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.ConsultationSensibleId;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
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
 * du fuseau de l'horloge, du plus récent au plus ancien, isolé par tenant ; activité d'un acteur en une requête, page en deux.
 */
class ConsultationsPostgresTest extends IntegrationPostgres {

    @Autowired
    private ConsultationSensibleRepository journal;

    @Autowired
    private ConsultationLecture lecture;

    @Autowired
    private ActiviteConsultations activite;

    @Autowired
    private Clock horloge;

    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;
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
        ConsultationSensible avecMotif = consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(10),
                Optional.of("vérification de paie")));
        ConsultationSensible sansMotif = consigner("alice", detail(NatureConsultation.EXPORT_NOMINATIF, UUID.randomUUID(), midi(11),
                Optional.empty()));

        // Act
        Page<ConsultationVue> page = lecture.lister(locataire, tous(), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).containsExactly(vue(sansMotif), vue(avecMotif));
    }

    @Test
    void doitFiltrerParActeurEtParJoursInclusDuFuseauDeLHorloge() {
        // Arrange
        List<ConsultationSensible> bornes = consultationsAutourDesBornes();

        // Act
        Page<ConsultationVue> page = lecture.lister(locataire, new CriteresConsultations(Optional.of("alice"), Optional.of(jour(10)),
                Optional.of(jour(12))), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(ConsultationVue::id).containsExactly(bornes.get(1).id().valeur(),
                bornes.get(0).id().valeur());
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
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(10), Optional.empty()));

        // Act
        Page<ConsultationVue> autre = lecture.lister(new LocataireId(UUID.randomUUID()), tous(), new Pagination(1, 20));

        // Assert
        assertThat(autre.total()).isZero();
        assertThat(autre.elements()).isEmpty();
    }

    @Test
    void doitTaireLActiviteDUnAutreTenant() {
        // Arrange
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(10), Optional.empty()));

        // Act
        ActiviteActeurVue activiteAutre = activite.activite(new LocataireId(UUID.randomUUID()), "alice",
                NatureConsultation.DEMASQUAGE_IDENTIFIANT.name(), Instant.EPOCH);

        // Assert
        assertThat(activiteAutre).isEqualTo(new ActiviteActeurVue(0, 0, Optional.empty()));
    }

    @Test
    void doitCompterLesConsultationsEtLesPersonnesDistinctesDUnActeurDepuisUnInstant() {
        // Arrange
        activiteVariee();

        // Act
        ActiviteActeurVue vue = activite.activite(locataire, "alice", NatureConsultation.DEMASQUAGE_IDENTIFIANT.name(), midi(10));

        // Assert
        assertThat(vue).isEqualTo(new ActiviteActeurVue(3, 2, Optional.of(midi(10))));
    }

    @Test
    void doitRendreUneActiviteVideApresLaDerniereConsultation() {
        // Arrange
        activiteVariee();

        // Act
        ActiviteActeurVue aucune = activite.activite(locataire, "alice", NatureConsultation.DEMASQUAGE_IDENTIFIANT.name(), midi(13));

        // Assert
        assertThat(aucune).isEqualTo(new ActiviteActeurVue(0, 0, Optional.empty()));
    }

    @Test
    void doitCalculerLActiviteEnUneRequete() {
        // Arrange
        activiteVariee();
        mesures.clear();

        // Act
        activite.activite(locataire, "alice", NatureConsultation.DEMASQUAGE_IDENTIFIANT.name(), midi(10));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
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

    private ConsultationSensible consigner(String acteur, Consultation detail) {
        ConsultationSensible consultation = new ConsultationSensible(new ConsultationSensibleId(UUID.randomUUID()), locataire,
                new Acteur(acteur), detail);
        journal.ajouter(consultation);
        return consultation;
    }

    private static Consultation detail(NatureConsultation nature, UUID personne, Instant moment, Optional<String> motif) {
        return new Consultation(nature, personne, UUID.randomUUID(), motif, moment);
    }

    private static ConsultationVue vue(ConsultationSensible consultation) {
        Consultation detail = consultation.consultation();
        return new ConsultationVue(consultation.id().valeur(), consultation.acteur().sujet(), detail.nature().name(), detail.personne(),
                detail.element(), detail.motif(), detail.moment());
    }

    /** Alice le 9 à midi, au tout début du 10, à la toute fin du 12 et au début du 13 ; Bob le 11. Rend les deux bornes incluses. */
    private List<ConsultationSensible> consultationsAutourDesBornes() {
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(9), Optional.empty()));
        ConsultationSensible debut = consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(),
                jour(10).atStartOfDay(horloge.getZone()).toInstant(), Optional.empty()));
        ConsultationSensible fin = consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(),
                jour(12).plusDays(1).atStartOfDay(horloge.getZone()).toInstant().minusMillis(1), Optional.empty()));
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(),
                jour(13).atStartOfDay(horloge.getZone()).toInstant(), Optional.empty()));
        consigner("bob", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(11), Optional.empty()));
        return List.of(debut, fin);
    }

    private List<UUID> troisAuMemeInstant() {
        return Stream.generate(() -> consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(10),
                Optional.empty()))).limit(3).map(consultation -> consultation.id().valeur()).toList();
    }

    /** Alice : trois démasquages d'une même personne (9, 10, 11), un d'une autre (12), un export ; Bob : un démasquage. */
    private void activiteVariee() {
        UUID personne = UUID.randomUUID();
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, personne, midi(9), Optional.empty()));
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, personne, midi(10), Optional.empty()));
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, personne, midi(11), Optional.empty()));
        consigner("alice", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(12), Optional.empty()));
        consigner("alice", detail(NatureConsultation.EXPORT_NOMINATIF, UUID.randomUUID(), midi(12), Optional.empty()));
        consigner("bob", detail(NatureConsultation.DEMASQUAGE_IDENTIFIANT, UUID.randomUUID(), midi(12), Optional.empty()));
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
