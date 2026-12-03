package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des registres d'incident (CA-T), exécuté contre les doublures et contre Spring Data JPA. */
public interface IncidentRegistresContrat {

    EvenementSecuriteRepository evenements();

    EvenementSecuriteLecture lecture();

    SeuilsDetectionRepository seuils();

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
            assertThat(lu.rubriques()).isEqualTo(IncidentFabrique.rubriques("Compte de l'acteur suspendu"));
            assertThat(lu.cloture()).isEqualTo(evenement.cloture());
        });
        assertThat(evenements().charger(new LocataireId(UUID.randomUUID()), evenement.origine().id())).isEmpty();
        assertThat(lecture().lire(locataire, evenement.origine().id().valeur().toString())).get()
                .satisfies(vue -> assertThat(vue.rapport()).isPresent());
    }

    @Test
    default void doitTrouverUnEvenementOuvertDeLActeurDansLaFenetre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        evenements().ajouter(IncidentFabrique.signale(locataire, "acteur-1", MAINTENANT.minusSeconds(600)));
        evenements().ajouter(IncidentFabrique.signale(locataire, "acteur-2", MAINTENANT.minusSeconds(7200)));

        // Act
        boolean ouvert = evenements().existeOuvertPour(locataire, "acteur-1", MAINTENANT.minusSeconds(3600));

        // Assert
        assertThat(ouvert).isTrue();
        assertThat(evenements().existeOuvertPour(locataire, "acteur-2", MAINTENANT.minusSeconds(3600))).isFalse();
        assertThat(evenements().existeOuvertPour(new LocataireId(UUID.randomUUID()), "acteur-1", MAINTENANT.minusSeconds(3600))).isFalse();
        Page<EvenementSecuriteVue> page = lecture().lister(locataire, new Pagination(1, 1));
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().extracting(EvenementSecuriteVue::acteurEnCause).isEqualTo("acteur-1");
    }

    @Test
    default void doitRemplacerLesSeuilsDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        seuils().enregistrer(locataire, new SeuilsDetection(5, Duration.ofMinutes(30)));

        // Act
        seuils().enregistrer(locataire, new SeuilsDetection(3, Duration.ofMinutes(60)));

        // Assert
        assertThat(seuils().charger(locataire)).contains(new SeuilsDetection(3, Duration.ofMinutes(60)));
        assertThat(seuils().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
