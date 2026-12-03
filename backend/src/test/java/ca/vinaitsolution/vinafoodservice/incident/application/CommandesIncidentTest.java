package ca.vinaitsolution.vinafoodservice.incident.application;

import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CloreEvenementCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CompleterRubriquesCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DefinirSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CloreEvenementGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CompleterRubriquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DefinirSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireEvenementSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.ListerEvenementsSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireEvenementSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.ListerEvenementsSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementClos;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementIntrouvable;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;
import ca.vinaitsolution.vinafoodservice.incident.doublure.EvenementSecuriteMemoire;
import ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique;
import ca.vinaitsolution.vinafoodservice.incident.doublure.SeuilsDetectionMemoire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Détection (CA-1, CA-3), signalement publié (CA-2), suivi et clôture (CA-4), seuils, sur doublures. */
class CommandesIncidentTest {

    private static final String DEMASQUAGE = "DEMASQUAGE_IDENTIFIANT";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final EvenementSecuriteMemoire evenements = new EvenementSecuriteMemoire();
    private final SeuilsDetectionMemoire seuils = new SeuilsDetectionMemoire();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private long consultations = 4;

    private DetecterAccesAnormalGestionnaire detection() {
        return new DetecterAccesAnormalGestionnaire(new DetecterAccesAnormalGestionnaire.Registres(evenements, seuils),
                (tenant, acteur, nature, depuis) -> new ActiviteActeurVue(consultations, 3, Optional.of(MAINTENANT.minusSeconds(1200))),
                new DetecterAccesAnormalGestionnaire.Services(IncidentFabrique.horloge(), UUID::randomUUID, publies::add,
                        new SeuilsDetection(20, Duration.ofHours(1))));
    }

    @Test
    void doitSignalerUnAccesAnormalAuDelaDuSeuilDuTenantAvecSesRubriques() {
        // Arrange
        seuils.enregistrer(locataire, new SeuilsDetection(3, Duration.ofHours(1)));

        // Act
        Optional<EvenementSecuriteId> signale = detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", DEMASQUAGE));

        // Assert
        assertThat(signale).isPresent();
        EvenementSecuriteVue vue = lire(signale.orElseThrow());
        assertThat(vue.statut()).isEqualTo("OUVERT");
        assertThat(vue.acteurEnCause()).isEqualTo("acteur-1");
        assertThat(vue.rubriques().personnesConcernees()).isEqualTo(3);
        assertThat(vue.rubriques().periodeDebut()).isEqualTo(MAINTENANT.minusSeconds(1200));
        assertThat(vue.rubriques().circonstances()).contains("4 démasquages en 60 minutes (seuil : 3)");
        assertThat(publies).containsExactly(new EvenementSecuriteSignale(locataire, signale.orElseThrow().valeur()));
    }

    @Test
    void doitNeSignalerQuUnEvenementParActeurEtParFenetre() {
        // Arrange
        seuils.enregistrer(locataire, new SeuilsDetection(3, Duration.ofHours(1)));
        detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", DEMASQUAGE));
        consultations = 5;

        // Act
        Optional<EvenementSecuriteId> second = detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", DEMASQUAGE));

        // Assert
        assertThat(second).isEmpty();
        assertThat(publies).hasSize(1);
    }

    @Test
    void doitAppliquerLeSeuilDeLaPlateformeEtIgnorerLesAutresNatures() {
        // Act
        Optional<EvenementSecuriteId> sousLeSeuil = detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", DEMASQUAGE));

        // Assert
        assertThat(sousLeSeuil).isEmpty();
        assertThat(detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", "EXPORT_NOMINATIF"))).isEmpty();
        assertThat(new LireSeuilsGestionnaire(seuils, new SeuilsDetection(20, Duration.ofHours(1))).traiter(new LireSeuilsRequete(locataire)))
                .contains(new SeuilsVue(20, 60, true));
    }

    @Test
    void doitCompleterLesRubriquesPuisClorParLeRapport() {
        // Arrange
        seuils.enregistrer(locataire, new SeuilsDetection(3, Duration.ofHours(1)));
        UUID id = detection().traiter(new DetecterAccesAnormalCommande(locataire, "acteur-1", DEMASQUAGE)).orElseThrow().valeur();
        new CompleterRubriquesGestionnaire(evenements).traiter(new CompleterRubriquesCommande(locataire, id, rubriques(" Mesures prises ")));

        // Act
        new CloreEvenementGestionnaire(evenements, IncidentFabrique.horloge()).traiter(new CloreEvenementCommande(locataire, id,
                new RapportVue(" Partage de session ", "Compte suspendu", "Formation obligatoire")));

        // Assert
        EvenementSecuriteVue vue = lire(new EvenementSecuriteId(id));
        assertThat(vue.statut()).isEqualTo("CLOS");
        assertThat(vue.rubriques().mesures()).isEqualTo("Mesures prises");
        assertThat(vue.rapport()).contains(new RapportVue("Partage de session", "Compte suspendu", "Formation obligatoire"));
        assertThat(vue.closLe()).contains(MAINTENANT);
        assertThatExceptionOfType(EvenementClos.class).isThrownBy(() -> new CompleterRubriquesGestionnaire(evenements)
                .traiter(new CompleterRubriquesCommande(locataire, id, rubriques("Autre"))));
    }

    @Test
    void doitRefuserParChampUnRapportIncomplet() {
        // Arrange
        CloreEvenementGestionnaire cloture = new CloreEvenementGestionnaire(evenements, IncidentFabrique.horloge());
        CloreEvenementCommande commande = new CloreEvenementCommande(locataire, UUID.randomUUID(), new RapportVue("", null, "Formation"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cloture.traiter(commande)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("causes", "incident.rapport-requis"), new ErreurChamp("actions", "incident.rapport-requis")));
    }

    @Test
    void doitRefuserLaClotureDUnEvenementInconnu() {
        // Arrange
        CloreEvenementGestionnaire cloture = new CloreEvenementGestionnaire(evenements, IncidentFabrique.horloge());
        CloreEvenementCommande commande = new CloreEvenementCommande(locataire, UUID.randomUUID(), new RapportVue("Cause", "Action", "Mesure"));

        // Act & Assert
        assertThatExceptionOfType(EvenementIntrouvable.class).isThrownBy(() -> cloture.traiter(commande));
    }

    static Stream<RubriquesVue> rubriquesIncompletes() {
        return Stream.of(new RubriquesVue("R", "C", MAINTENANT, MAINTENANT.minusSeconds(1), MAINTENANT, 1, 1, "M"),
                new RubriquesVue("R", "C", null, MAINTENANT, MAINTENANT, 1, 1, "M"), new RubriquesVue("R", "C", MAINTENANT, null, MAINTENANT, 1, 1, "M"),
                new RubriquesVue("R", "C", MAINTENANT, MAINTENANT, null, 1, 1, "M"), new RubriquesVue("R", "C", MAINTENANT, MAINTENANT, MAINTENANT, 1, 2, "M"),
                new RubriquesVue("R", "C", MAINTENANT, MAINTENANT, MAINTENANT, 1, -1, "M"), new RubriquesVue("R", "C", MAINTENANT, MAINTENANT, MAINTENANT, 1, 1, ""),
                new RubriquesVue("", "C", MAINTENANT, MAINTENANT, MAINTENANT, 1, 1, "M"), new RubriquesVue("R", " ", MAINTENANT, MAINTENANT, MAINTENANT, 1, 1, "M"));
    }

    @ParameterizedTest
    @MethodSource("rubriquesIncompletes")
    void doitRefuserDesRubriquesIncompletesOuIncoherentesAvantToutAccesAuRegistre(RubriquesVue saisies) {
        // Arrange
        CompleterRubriquesCommande commande = new CompleterRubriquesCommande(locataire, UUID.randomUUID(), saisies);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CompleterRubriquesGestionnaire(evenements).traiter(commande));
    }

    @Test
    void doitRefuserDeCompleterUnEvenementInconnu() {
        // Arrange
        CompleterRubriquesCommande commande = new CompleterRubriquesCommande(locataire, UUID.randomUUID(), rubriques("Mesures"));

        // Act & Assert
        assertThatExceptionOfType(EvenementIntrouvable.class).isThrownBy(() -> new CompleterRubriquesGestionnaire(evenements).traiter(commande));
    }

    @Test
    void doitFixerLesSeuilsDuTenant() {
        // Act
        new DefinirSeuilsGestionnaire(seuils).traiter(new DefinirSeuilsCommande(locataire, 5, 30));

        // Assert
        assertThat(new LireSeuilsGestionnaire(seuils, new SeuilsDetection(20, Duration.ofHours(1))).traiter(new LireSeuilsRequete(locataire)))
                .contains(new SeuilsVue(5, 30, false));
    }

    @Test
    void doitRefuserParChampDesSeuilsAbsentsOuHorsBornes() {
        // Arrange
        DefinirSeuilsGestionnaire definition = new DefinirSeuilsGestionnaire(seuils);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(new DefinirSeuilsCommande(locataire, null, 2000)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("seuil", "incident.seuil-invalide"),
                        new ErreurChamp("fenetreMinutes", "incident.fenetre-invalide")));
    }

    @Test
    void doitRefuserUnSeuilNulEtUneFenetreAbsente() {
        // Arrange
        DefinirSeuilsGestionnaire definition = new DefinirSeuilsGestionnaire(seuils);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(new DefinirSeuilsCommande(locataire, 0, null)));
    }

    private static RubriquesVue rubriques(String mesures) {
        return new RubriquesVue("Identifiants de 3 dossiers", "Démasquages répétés", MAINTENANT.minusSeconds(3600), MAINTENANT, MAINTENANT, 3, 3,
                mesures);
    }

    private EvenementSecuriteVue lire(EvenementSecuriteId id) {
        assertThat(new ListerEvenementsSecuriteGestionnaire(evenements).traiter(new ListerEvenementsSecuriteRequete(locataire,
                new Pagination(1, 20))).total()).isPositive();
        return new LireEvenementSecuriteGestionnaire(evenements).traiter(new LireEvenementSecuriteRequete(locataire, id.valeur().toString()))
                .orElseThrow();
    }
}
