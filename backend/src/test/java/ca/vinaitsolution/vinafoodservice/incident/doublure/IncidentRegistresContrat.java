package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.FacteursVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des registres d'incident (CA-T), exécuté contre les doublures et contre Spring Data JPA. */
public interface IncidentRegistresContrat {

    ParametresDetection.Reglages PLATEFORME = new ParametresDetection.Reglages(new RegleDetection(10, Duration.ofMinutes(15)),
            new RegleDetection(20, Duration.ofHours(1)));

    EvenementSecuriteRepository evenements();

    EvenementSecuriteLecture lecture();

    ParametresDetectionRepository seuils();

    @Test
    default void doitConserverPuisClorUnEvenementDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        EvenementSecurite evenement = IncidentFabrique.signale(locataire, "acteur-1", MAINTENANT);
        evenements().ajouter(evenement);
        evenement.completer(IncidentFabrique.rubriques("Compte de l'acteur suspendu"));
        evenement.clore(new EvenementSecurite.Cloture(new RapportPostEvenement("Partage de session", "Compte suspendu", "Formation"), MAINTENANT));

        // Act
        evenements().mettreAJour(evenement);

        // Assert
        assertThat(evenements().charger(locataire, evenement.origine().id())).get().satisfies(lu -> {
            assertThat(lu.statut().name()).isEqualTo("CLOS");
            assertThat(lu.origine()).isEqualTo(evenement.origine());
            assertThat(lu.rubriques()).isEqualTo(IncidentFabrique.rubriques("Compte de l'acteur suspendu"));
            assertThat(lu.cloture()).isEqualTo(evenement.cloture());
        });
        assertThat(evenements().charger(new LocataireId(UUID.randomUUID()), evenement.origine().id())).isEmpty();
        assertThat(lecture().lire(locataire, evenement.origine().id().valeur().toString())).get().satisfies(vue -> {
            assertThat(vue.rapport()).isPresent();
            assertThat(vue.facteurs()).contains(new FacteursVue(11, 10, 15));
        });
        assertThat(lecture().lire(new LocataireId(UUID.randomUUID()), evenement.origine().id().valeur().toString())).isEmpty();
    }

    @Test
    default void doitLireUnEvenementHistoriqueSansFacteurs() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        EvenementSecurite historique = IncidentFabrique.historique(locataire, "acteur-1", MAINTENANT);

        // Act
        evenements().ajouter(historique);

        // Assert
        assertThat(evenements().charger(locataire, historique.origine().id())).get()
                .satisfies(lu -> assertThat(lu.origine().facteurs()).isEmpty());
        assertThat(lecture().lire(locataire, historique.origine().id().valeur().toString())).get().satisfies(vue -> {
            assertThat(vue.facteurs()).isEmpty();
            assertThat(vue.nature()).isEqualTo("ACCES_ANORMAL");
        });
    }

    @Test
    default void doitTrouverUnEvenementOuvertDeLActeurEtDeLaNatureDansLaFenetre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        evenements().ajouter(IncidentFabrique.signale(locataire, "acteur-1", MAINTENANT.minusSeconds(600)));
        evenements().ajouter(IncidentFabrique.signale(locataire, "acteur-2", MAINTENANT.minusSeconds(7200)));
        EvenementSecurite clos = IncidentFabrique.signale(locataire, "acteur-3", MAINTENANT.minusSeconds(60));
        clos.clore(new EvenementSecurite.Cloture(new RapportPostEvenement("Cause", "Action", "Mesure"), MAINTENANT));
        evenements().ajouter(clos);

        // Act
        boolean ouvert = evenements().existeOuvertPour(locataire, "acteur-1", NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES,
                MAINTENANT.minusSeconds(3600));

        // Assert
        assertThat(ouvert).isTrue();
        assertThat(evenements().existeOuvertPour(locataire, "acteur-1", NatureEvenement.EXPORTS_MASSIFS, MAINTENANT.minusSeconds(3600)))
                .isFalse();
        assertThat(evenements().existeOuvertPour(locataire, "acteur-2", NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES,
                MAINTENANT.minusSeconds(3600))).isFalse();
        assertThat(evenements().existeOuvertPour(locataire, "acteur-3", NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES,
                MAINTENANT.minusSeconds(3600))).isFalse();
        assertThat(evenements().existeOuvertPour(new LocataireId(UUID.randomUUID()), "acteur-1",
                NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES, MAINTENANT.minusSeconds(3600))).isFalse();
        Page<EvenementSecuriteVue> page = lecture().lister(locataire, new Pagination(1, 1));
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).singleElement().extracting(EvenementSecuriteVue::acteurEnCause).isEqualTo("acteur-3");
    }

    @Test
    default void doitEnregistrerPuisRemplacerLesReglesSurLaVersionLueDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresDetection premieres = ParametresDetection.parDefaut(locataire, PLATEFORME);
        ParametresDetection.Reglages propres = new ParametresDetection.Reglages(new RegleDetection(3, Duration.ofMinutes(5)),
                new RegleDetection(7, Duration.ofMinutes(30)));
        premieres.remplacer(propres, new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), MAINTENANT));
        seuils().enregistrer(premieres, VersionAgregat.INITIALE);
        ParametresDetection secondes = seuils().charger(locataire).orElseThrow();
        secondes.remplacer(PLATEFORME, new Modification(new VersionAgregat(1), new Acteur("adjoint"), MAINTENANT.plusSeconds(60)));

        // Act
        seuils().enregistrer(secondes, new VersionAgregat(1));

        // Assert
        assertThat(seuils().charger(locataire)).get().satisfies(lues -> {
            assertThat(lues.reglages()).isEqualTo(PLATEFORME);
            assertThat(lues.revision().version()).isEqualTo(new VersionAgregat(2));
            assertThat(lues.revision().auteur()).contains(new Acteur("adjoint"));
            assertThat(lues.revision().le()).isEqualTo(MAINTENANT.plusSeconds(60));
        });
        assertThat(seuils().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepasseeEnNommantSonAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresDetection premieres = ParametresDetection.parDefaut(locataire, PLATEFORME);
        premieres.remplacer(PLATEFORME, new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), MAINTENANT));
        seuils().enregistrer(premieres, VersionAgregat.INITIALE);
        ParametresDetection concurrentes = ParametresDetection.parDefaut(locataire, PLATEFORME);
        concurrentes.remplacer(PLATEFORME, new Modification(VersionAgregat.INITIALE, new Acteur("adjoint"), MAINTENANT));

        // Act
        Throwable refus = catchThrowable(() -> seuils().enregistrer(concurrentes, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> assertThat(conflit.sujetAuteur()).contains("rssi"));
        assertThat(seuils().charger(locataire)).get().satisfies(lues -> assertThat(lues.revision().auteur()).contains(new Acteur("rssi")));
    }

    @Test
    default void doitRefuserUneMiseAJourDeReglesJamaisEnregistrees() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresDetection fantomes = new ParametresDetection(locataire, PLATEFORME,
                new Revision(new VersionAgregat(3), Optional.of(new Acteur("rssi")),
                        MAINTENANT));

        // Act
        Throwable refus = catchThrowable(() -> seuils().enregistrer(fantomes, new VersionAgregat(2)));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> assertThat(conflit.sujetAuteur()).isEmpty());
        assertThat(seuils().charger(locataire)).isEmpty();
    }
}
