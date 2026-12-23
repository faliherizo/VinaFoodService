package ca.vinaitsolution.vinafoodservice.incident.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CloreEvenementCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.CompleterRubriquesCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.RemplacerSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CloreEvenementGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.CompleterRubriquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.RemplacerSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireEvenementSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.ListerEvenementsSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireEvenementSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.LireSeuilsGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire.ListerEvenementsSecuriteGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.FacteursVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementClos;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementIntrouvable;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.doublure.EvenementSecuriteMemoire;
import ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique;
import ca.vinaitsolution.vinafoodservice.incident.doublure.ParametresDetectionMemoire;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Détection (ADR 0196), signalement publié, suivi et clôture, règles de détection versionnées, sur doublures. */
class CommandesIncidentTest {

    private static final ParametresDetection.Reglages PLATEFORME = new ParametresDetection.Reglages(
            new RegleDetection(10, Duration.ofMinutes(15)), new RegleDetection(20, Duration.ofHours(1)));
    private static final Acteur RSSI = new Acteur("rssi");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final EvenementSecuriteMemoire evenements = new EvenementSecuriteMemoire();
    private final ParametresDetectionMemoire seuils = new ParametresDetectionMemoire();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final List<Instant> depuis = new ArrayList<>();
    private ActiviteAcces.Constat constat = new ActiviteAcces.Constat(4, Optional.of(MAINTENANT.minusSeconds(600)));

    private DetecterAccesAnormalGestionnaire detection() {
        return new DetecterAccesAnormalGestionnaire(new DetecterAccesAnormalGestionnaire.Registres(evenements, seuils),
                (tenant, sujet, genre, instant) -> {
                    depuis.add(instant);
                    return constat;
                }, new DetecterAccesAnormalGestionnaire.Services(IncidentFabrique.horloge(), UUID::randomUUID, publies::add, PLATEFORME));
    }

    private RemplacerSeuilsGestionnaire remplacement() {
        return new RemplacerSeuilsGestionnaire(seuils, IncidentFabrique.horloge(), PLATEFORME);
    }

    private void regler(int seuilEchecs, int fenetreEchecs, int seuilExports, int fenetreExports) {
        VersionAgregat lue = seuils.charger(locataire).map(p -> p.revision().version()).orElse(VersionAgregat.INITIALE);
        remplacement().traiter(new RemplacerSeuilsCommande(locataire, lue, new RemplacerSeuilsCommande.RegleSaisie(seuilEchecs, fenetreEchecs),
                new RemplacerSeuilsCommande.RegleSaisie(seuilExports, fenetreExports), RSSI));
    }

    private Optional<EvenementSecuriteId> detecter(String sujet, ActiviteAccesConsignee.Genre genre) {
        return detection().traiter(new DetecterAccesAnormalCommande(locataire, sujet, genre));
    }

    @Test
    void doitSignalerDesEchecsRepetesAuDelaDuSeuilDuTenantAvecSesFacteursEtSesRubriques() {
        // Arrange
        regler(3, 60, 20, 60);

        // Act
        Optional<EvenementSecuriteId> signale = detecter("sujet-1", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);

        // Assert
        EvenementSecuriteVue vue = lire(signale.orElseThrow());
        assertThat(vue.statut()).isEqualTo("OUVERT");
        assertThat(vue.nature()).isEqualTo("ECHECS_AUTHENTIFICATION_REPETES");
        assertThat(vue.acteurEnCause()).isEqualTo("sujet-1");
        assertThat(vue.facteurs()).contains(new FacteursVue(4, 3, 60));
        assertThat(vue.rubriques().personnesConcernees()).isZero();
        assertThat(vue.rubriques().periodeDebut()).isEqualTo(MAINTENANT.minusSeconds(600));
        assertThat(vue.rubriques().periodeFin()).isEqualTo(MAINTENANT);
        assertThat(vue.rubriques().circonstances()).contains("4 échecs d'authentification du compte sujet-1 en 60 minutes (seuil : 3)");
        assertThat(vue.rubriques().renseignementsVises()).contains("Accès au compte sujet-1");
        assertThat(depuis).containsExactly(MAINTENANT.minus(Duration.ofMinutes(60)));
        assertThat(publies).containsExactly(new EvenementSecuriteSignale(locataire, signale.orElseThrow().valeur()));
    }

    @Test
    void doitSignalerDesExportsMassifsSelonLaRegleDesExports() {
        // Arrange
        regler(1, 5, 3, 30);
        constat = new ActiviteAcces.Constat(4, Optional.empty());

        // Act
        Optional<EvenementSecuriteId> signale = detecter("sujet-1", ActiviteAccesConsignee.Genre.EXPORT);

        // Assert
        EvenementSecuriteVue vue = lire(signale.orElseThrow());
        assertThat(vue.nature()).isEqualTo("EXPORTS_MASSIFS");
        assertThat(vue.facteurs()).contains(new FacteursVue(4, 3, 30));
        assertThat(vue.rubriques().circonstances()).contains("4 exports de données par l'utilisateur sujet-1 en 30 minutes (seuil : 3)");
        assertThat(vue.rubriques().renseignementsVises()).contains("Données exportées par sujet-1");
        assertThat(vue.rubriques().periodeDebut()).isEqualTo(MAINTENANT.minus(Duration.ofMinutes(30)));
    }

    @Test
    void doitNeSignalerQuUnEvenementParSujetParNatureEtParFenetre() {
        // Arrange
        regler(3, 60, 3, 60);
        detecter("sujet-1", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);
        constat = new ActiviteAcces.Constat(5, Optional.of(MAINTENANT.minusSeconds(600)));

        // Act
        Optional<EvenementSecuriteId> second = detecter("sujet-1", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);

        // Assert
        assertThat(second).isEmpty();
        assertThat(detecter("sujet-1", ActiviteAccesConsignee.Genre.EXPORT)).isPresent();
        assertThat(detecter("sujet-2", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION)).isPresent();
        assertThat(publies).hasSize(3);
    }

    @Test
    void doitAppliquerLesReglesDeLaPlateformeSansRienSignalerAuSeuil() {
        // Arrange
        constat = new ActiviteAcces.Constat(10, Optional.of(MAINTENANT.minusSeconds(60)));

        // Act
        Optional<EvenementSecuriteId> auSeuil = detecter("sujet-1", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);

        // Assert
        assertThat(auSeuil).isEmpty();
        assertThat(depuis).containsExactly(MAINTENANT.minus(Duration.ofMinutes(15)));
        assertThat(publies).isEmpty();
        assertThat(new LireSeuilsGestionnaire(seuils, PLATEFORME).traiter(new LireSeuilsRequete(locataire))).contains(new SeuilsVue(
                new SeuilsVue.RegleVue(10, 15), new SeuilsVue.RegleVue(20, 60), 0, true));
    }

    @Test
    void doitCompleterLesRubriquesPuisClorParLeRapport() {
        // Arrange
        regler(3, 60, 3, 60);
        UUID id = detecter("sujet-1", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION).orElseThrow().valeur();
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
    void doitRemplacerLesReglesDuTenantSurLaVersionLue() {
        // Arrange
        regler(5, 30, 40, 120);

        // Act
        SeuilsVue vue = remplacement().traiter(new RemplacerSeuilsCommande(locataire, new VersionAgregat(1),
                new RemplacerSeuilsCommande.RegleSaisie(6, 15), new RemplacerSeuilsCommande.RegleSaisie(50, 60), RSSI));

        // Assert
        assertThat(vue).isEqualTo(new SeuilsVue(new SeuilsVue.RegleVue(6, 15), new SeuilsVue.RegleVue(50, 60), 2, false));
        assertThat(new LireSeuilsGestionnaire(seuils, PLATEFORME).traiter(new LireSeuilsRequete(locataire))).contains(vue);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        regler(5, 30, 40, 120);
        RemplacerSeuilsCommande perimee = new RemplacerSeuilsCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerSeuilsCommande.RegleSaisie(6, 15), new RemplacerSeuilsCommande.RegleSaisie(50, 60), new Acteur("adjoint"));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> remplacement().traiter(perimee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains("rssi"));
    }

    @Test
    void doitRefuserParChampDesReglesAbsentesOuHorsBornes() {
        // Arrange
        RemplacerSeuilsCommande commande = new RemplacerSeuilsCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerSeuilsCommande.RegleSaisie(null, 2000), null, RSSI);

        // Act
        Throwable refus = catchThrowable(() -> remplacement().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class).extracting(erreur -> ((ValidationEchouee) erreur).erreurs()).isEqualTo(List.of(
                new ErreurChamp("echecsAuthentification.seuil", "incident.seuil-invalide"),
                new ErreurChamp("echecsAuthentification.fenetreMinutes", "incident.fenetre-invalide"),
                new ErreurChamp("exports.seuil", "incident.seuil-invalide"),
                new ErreurChamp("exports.fenetreMinutes", "incident.fenetre-invalide")));
        assertThat(seuils.charger(locataire)).isEmpty();
    }

    @Test
    void doitRefuserUnSeuilNulEtUneFenetreAbsenteSurLeurSeulChamp() {
        // Arrange
        RemplacerSeuilsCommande commande = new RemplacerSeuilsCommande(locataire, VersionAgregat.INITIALE,
                new RemplacerSeuilsCommande.RegleSaisie(0, 60), new RemplacerSeuilsCommande.RegleSaisie(5, null), RSSI);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement().traiter(commande))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(
                        new ErreurChamp("echecsAuthentification.seuil", "incident.seuil-invalide"),
                        new ErreurChamp("exports.fenetreMinutes", "incident.fenetre-invalide")));
    }

    @Test
    void doitExigerLeTenantLaVersionEtLAuteurDesCommandes() {
        // Arrange
        ActiviteAccesConsignee.Genre export = ActiviteAccesConsignee.Genre.EXPORT;
        List<ThrowingCallable> constructions = List.of(() -> new RemplacerSeuilsCommande(null, VersionAgregat.INITIALE, null, null, RSSI),
                () -> new RemplacerSeuilsCommande(locataire, null, null, null, RSSI),
                () -> new RemplacerSeuilsCommande(locataire, VersionAgregat.INITIALE, null, null, null),
                () -> new DetecterAccesAnormalCommande(null, "s", export), () -> new DetecterAccesAnormalCommande(locataire, null, export),
                () -> new DetecterAccesAnormalCommande(locataire, "s", null));

        // Act & Assert
        assertThat(constructions).allSatisfy(construction -> assertThatNullPointerException().isThrownBy(construction));
    }

    private static RubriquesVue rubriques(String mesures) {
        return new RubriquesVue("Identifiants de 3 dossiers", "Échecs répétés", MAINTENANT.minusSeconds(3600), MAINTENANT, MAINTENANT, 3, 3,
                mesures);
    }

    private EvenementSecuriteVue lire(EvenementSecuriteId id) {
        assertThat(new ListerEvenementsSecuriteGestionnaire(evenements).traiter(new ListerEvenementsSecuriteRequete(locataire,
                new Pagination(1, 20))).total()).isPositive();
        return new LireEvenementSecuriteGestionnaire(evenements).traiter(new LireEvenementSecuriteRequete(locataire, id.valeur().toString()))
                .orElseThrow();
    }
}
