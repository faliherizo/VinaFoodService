package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireContratRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireListePrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireReferencesTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireResumeQuarantaineRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerContratsRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerLignesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerListesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireReferencesTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireResumeQuarantaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerContratsGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerLignesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerListesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Requêtes de la tarification sur doublures (VF-03, CA-8, CA-12 à CA-14) : critères transmis, état au jour, 404, portée en lecture. */
class RequetesTarificationTest {

    private static final LocataireId LOCATAIRE = TarificationFabrique.locataire();
    private static final Pagination PAGINATION = new Pagination(2, 10);
    private static final ListePrixId LISTE = new ListePrixId(LectureTarificationFixe.LISTE.id());
    private static final PorteeTarification LECTURE = PorteeTarificationFixe.ouverteA(PermissionTarification.LIRE);
    private static final PorteeTarification SANS_LECTURE = PorteeTarificationFixe.fermeeA(PermissionTarification.LIRE);

    private final LectureTarificationFixe lecture = new LectureTarificationFixe(LOCATAIRE);
    private final HorlogeReglable horloge = new HorlogeReglable(TarificationFabrique.INSTANT);

    @Test
    void doitListerLesListesDuFournisseurEnQuarantaine() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();

        // Act
        Page<ListePrixVue> page = new ListerListesPrixGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(new ListerListesPrixRequete(LOCATAIRE,
                Optional.of(fournisseur), true, PAGINATION));

        // Assert
        assertThat(page.elements()).containsExactly(LectureTarificationFixe.LISTE);
        assertThat(lecture.appels()).containsExactly(List.of("listes", LOCATAIRE,
                new CriteresListesPrix(Optional.of(new FournisseurId(fournisseur)), true), PAGINATION));
    }

    @Test
    void doitListerToutesLesListesSansFiltre() {
        // Act
        new ListerListesPrixGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(new ListerListesPrixRequete(LOCATAIRE, Optional.empty(), false,
                PAGINATION));

        // Assert
        assertThat(lecture.appels()).containsExactly(List.of("listes", LOCATAIRE, new CriteresListesPrix(Optional.empty(), false),
                PAGINATION));
    }

    @Test
    void doitLireUneListeDuTenant() {
        // Act
        Optional<ListePrixVue> liste = new LireListePrixGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(new LireListePrixRequete(LOCATAIRE, LISTE));

        // Assert
        assertThat(liste).contains(LectureTarificationFixe.LISTE);
    }

    @Test
    void doitListerLesLignesFiltreesParStatut() {
        // Act
        Page<LignePrixVue> page = new ListerLignesPrixGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(new ListerLignesPrixRequete(LOCATAIRE, LISTE,
                Optional.of("EN_QUARANTAINE"), PAGINATION));

        // Assert
        assertThat(page.elements()).containsExactly(LectureTarificationFixe.LIGNE);
        assertThat(lecture.appels()).containsExactly(List.of("lignes", LOCATAIRE, LISTE, Optional.of(StatutLigne.EN_QUARANTAINE),
                PAGINATION));
    }

    @Test
    void doitListerToutesLesLignesSansStatut() {
        // Act
        new ListerLignesPrixGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(new ListerLignesPrixRequete(LOCATAIRE, LISTE, Optional.empty(),
                PAGINATION));

        // Assert
        assertThat(lecture.appels()).containsExactly(List.of("lignes", LOCATAIRE, LISTE, Optional.empty(), PAGINATION));
    }

    @Test
    void doitRefuserUnStatutDeLigneInconnu() {
        // Arrange
        ListerLignesPrixRequete requete = new ListerLignesPrixRequete(LOCATAIRE, LISTE, Optional.of("en_quarantaine"), PAGINATION);
        ListerLignesPrixGestionnaire gestionnaire = new ListerLignesPrixGestionnaire(lecture, LECTURE, visibilite(lecture));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("statut", "tarification.ligne.statut-inconnu"));
    }

    @Test
    void doitRefuserLaPorteeAvantDeValiderLeStatut() {
        // Arrange
        ListerLignesPrixRequete requete = new ListerLignesPrixRequete(LOCATAIRE, LISTE, Optional.of("inconnu"), PAGINATION);
        ListerLignesPrixGestionnaire gestionnaire = new ListerLignesPrixGestionnaire(lecture, SANS_LECTURE, visibilite(lecture));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitRefuserLesLignesDUneListeDUnAutreTenant() {
        // Arrange
        ListerLignesPrixRequete requete = new ListerLignesPrixRequete(TarificationFabrique.locataire(), LISTE, Optional.empty(), PAGINATION);
        ListerLignesPrixGestionnaire gestionnaire = new ListerLignesPrixGestionnaire(lecture, LECTURE, visibilite(lecture));

        // Act & Assert
        assertThatExceptionOfType(ListePrixIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitListerLesContratsDuFournisseurAvecLeurEtatAuJour() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();

        // Act
        Page<ContratVue> page = new ListerContratsGestionnaire(lecture, LECTURE, visibilite(lecture), horloge).traiter(new ListerContratsRequete(LOCATAIRE,
                Optional.of(fournisseur), PAGINATION));

        // Assert
        assertThat(page.elements()).containsExactly(LectureTarificationFixe.CONTRAT);
        assertThat(lecture.appels()).containsExactly(List.of("contrats", LOCATAIRE,
                new CriteresContrats(Optional.of(new FournisseurId(fournisseur)), TarificationFabrique.AUJOURDHUI), PAGINATION));
    }

    @Test
    void doitLireLaFicheDUnContratAuJour() {
        // Arrange
        ContratId contrat = new ContratId(LectureTarificationFixe.CONTRAT.id());

        // Act
        Optional<ContratDetailVue> fiche = new LireContratGestionnaire(lecture, LECTURE, visibilite(lecture), horloge).traiter(new LireContratRequete(LOCATAIRE,
                contrat));

        // Assert
        assertThat(fiche).contains(new ContratDetailVue(LectureTarificationFixe.CONTRAT, List.of()));
        assertThat(lecture.appels()).containsExactly(List.of("contrat", LOCATAIRE, contrat, TarificationFabrique.AUJOURDHUI));
    }

    @Test
    void doitLireLesReferencesDuTenant() {
        // Act
        ReferencesTarificationVue references = new LireReferencesTarificationGestionnaire(new ReferencesTarificationFixes(), LECTURE, visibilite(lecture))
                .traiter(new LireReferencesTarificationRequete(LOCATAIRE));

        // Assert
        assertThat(references).isEqualTo(new ReferencesTarificationVue(List.of(ReferencesTarificationFixes.DISTRIBUTION_NORD),
                List.of(ReferencesTarificationFixes.CAMP, ReferencesTarificationFixes.CHANTIER), "TENANT"));
    }

    @Test
    void doitLireLeResumeDeLaQuarantaineDuTenant() {
        // Act
        ResumeQuarantaineVue resume = new LireResumeQuarantaineGestionnaire(lecture, LECTURE, visibilite(lecture)).traiter(
                new LireResumeQuarantaineRequete(LOCATAIRE));

        // Assert
        assertThat(resume).isEqualTo(LectureTarificationFixe.RESUME);
        assertThat(lecture.appels()).containsExactly(List.of("resume", LOCATAIRE, Optional.empty()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lecturesHorsPortee")
    void doitExigerLaPermissionDeLire(String requete, ThrowingCallable lectureHorsPortee) {
        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(lectureHorsPortee);
    }

    static Stream<Arguments> lecturesHorsPortee() {
        LectureTarificationFixe lecture = new LectureTarificationFixe(LOCATAIRE);
        HorlogeReglable horloge = new HorlogeReglable(TarificationFabrique.INSTANT);
        return Stream.of(
                Arguments.of("listes", (ThrowingCallable) () -> new ListerListesPrixGestionnaire(lecture, SANS_LECTURE, visibilite(lecture))
                        .traiter(new ListerListesPrixRequete(LOCATAIRE, Optional.empty(), false, PAGINATION))),
                Arguments.of("liste", (ThrowingCallable) () -> new LireListePrixGestionnaire(lecture, SANS_LECTURE, visibilite(lecture))
                        .traiter(new LireListePrixRequete(LOCATAIRE, LISTE))),
                Arguments.of("lignes", (ThrowingCallable) () -> new ListerLignesPrixGestionnaire(lecture, SANS_LECTURE, visibilite(lecture))
                        .traiter(new ListerLignesPrixRequete(LOCATAIRE, LISTE, Optional.empty(), PAGINATION))),
                Arguments.of("contrats", (ThrowingCallable) () -> new ListerContratsGestionnaire(lecture, SANS_LECTURE, visibilite(lecture), horloge)
                        .traiter(new ListerContratsRequete(LOCATAIRE, Optional.empty(), PAGINATION))),
                Arguments.of("contrat", (ThrowingCallable) () -> new LireContratGestionnaire(lecture, SANS_LECTURE, visibilite(lecture), horloge)
                        .traiter(new LireContratRequete(LOCATAIRE, new ContratId(UUID.randomUUID())))),
                Arguments.of("références", (ThrowingCallable) () -> new LireReferencesTarificationGestionnaire(new ReferencesTarificationFixes(), SANS_LECTURE, visibilite(lecture)).traiter(new LireReferencesTarificationRequete(LOCATAIRE))),
                Arguments.of("résumé", (ThrowingCallable) () -> new LireResumeQuarantaineGestionnaire(lecture, SANS_LECTURE, visibilite(lecture))
                        .traiter(new LireResumeQuarantaineRequete(LOCATAIRE))));
    }

    private static VisibiliteTarification visibilite(LectureTarificationFixe lecture) {
        return new VisibiliteTarification(lecture, new HorlogeReglable(TarificationFabrique.INSTANT));
    }
}
