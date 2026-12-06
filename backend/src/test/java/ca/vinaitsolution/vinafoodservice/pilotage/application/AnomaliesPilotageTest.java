package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAnomaliesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.TraiterAnomalieCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ContexteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ResultatAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAnomaliesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.VersionAnomaliesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AnomalieIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAnomaliesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAnomalies;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Anomalies de saisie (VF-31, EF-63, ADR 0155) : registre des détecteurs sous la portée et les paramètres du tenant, états tirés des
 * traitements en ajout seul, filtres et page, traitement d'une anomalie lisible, paramètres versionnés, alerte « Anomalie » (VF-14).
 */
class AnomaliesPilotageTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate HIER = BancAnomalies.AUJOURDHUI.minusDays(1);
    private static final Acteur PILOTE = new Acteur("pilote");

    private final BancAnomalies banc = new BancAnomalies().toutLeTenant();

    /** Au camp : une présence corrigée quatre fois (avertissement) et, hier au dîner, des portions servies sans présence (critique). */
    @BeforeEach
    void preparer() {
        IntStream.range(0, 5).forEach(rang -> banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRESENCE, HIER, banc.souper,
                Optional.of(150 + rang), BancAnomalies.CHEF, MAINTENANT.minusSeconds(3_600L - rang * 60L))));
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(HIER, banc.diner, BigDecimal.ZERO));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(HIER, banc.diner, BigDecimal.valueOf(20)));
    }

    private AnomaliesRequete requete(Optional<String> type, Optional<String> etat) {
        return new AnomaliesRequete(banc.locataire, new AnomaliesRequete.Filtres(Optional.empty(), type, etat, Optional.empty()),
                new Pagination(1, 20));
    }

    private String cle(TypeAnomalie type) {
        return banc.calcul().anomalies(banc.locataire, Optional.empty(), BancAnomalies.AUJOURDHUI.minusDays(13)).anomalies().stream()
                .filter(vue -> vue.anomalie().type() == type).findFirst().orElseThrow().anomalie().cle();
    }

    private void traiter(String cle, EtatAnomalie decision, Instant le) {
        banc.traitements.ajouter(banc.locataire, new TraitementAnomalie(UUID.randomUUID(), new TraitementAnomalie.Cible(cle, banc.camp),
                decision, Optional.of("Vérifié avec le gérant"), PILOTE, le));
    }

    @Test
    void doitListerLesAnomaliesOuvertesDeLaPlusGraveALaMoinsGrave() {
        // Act
        AnomaliesPilotageVue vue = banc.anomalies().traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.page().elements()).extracting(anomalie -> anomalie.anomalie().type())
                .containsExactly(TypeAnomalie.SAISIE_INCOHERENTE, TypeAnomalie.CORRECTIONS_REPETEES);
        assertThat(vue.page().elements()).extracting(AnomalieVue::nomSite).containsOnly("Camp Lac-Vert");
        assertThat(vue.page().elements()).extracting(AnomalieVue::etat).containsOnly(EtatAnomalie.A_EXAMINER);
        assertThat(vue.aExaminer()).isEqualTo(2);
        assertThat(vue.depuis()).isEqualTo(BancAnomalies.AUJOURDHUI.minusDays(13));
        assertThat(vue.sites()).extracting(SitePilotageVue::nom).containsExactly("Camp Lac-Vert", "Cafétéria Centre-Nord");
        assertThat(vue.indisponibles()).isEmpty();
    }

    @Test
    void doitLireLesSaisiesEtLesLibellesSansRepeterLesLecturesParSiteDansUneSeuleLecture() {
        // Act
        AnomaliesPilotageVue vue = banc.anomalies().traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.sites()).hasSize(2);
        assertThat(banc.lecturesSaisies).isEqualTo(2);
        assertThat(banc.lecturesLibelles).isEqualTo(1);
        assertThat(banc.lecture.lectures()).isEqualTo(1);
    }

    @Test
    void doitTirerLEtatDuDernierTraitementEtMasquerLesAnomaliesClosesParDefaut() {
        // Arrange
        String incoherence = cle(TypeAnomalie.SAISIE_INCOHERENTE);
        traiter(incoherence, EtatAnomalie.PRISE_EN_CHARGE, MAINTENANT);
        traiter(incoherence, EtatAnomalie.JUSTIFIEE, MAINTENANT.plusSeconds(60));
        traiter(cle(TypeAnomalie.CORRECTIONS_REPETEES), EtatAnomalie.PRISE_EN_CHARGE, MAINTENANT);

        // Act
        AnomaliesPilotageVue vue = banc.anomalies().traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.page().elements()).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.anomalie().type()).isEqualTo(TypeAnomalie.CORRECTIONS_REPETEES);
            assertThat(anomalie.etat()).isEqualTo(EtatAnomalie.PRISE_EN_CHARGE);
        });
        assertThat(vue.aExaminer()).isZero();
    }

    @Test
    void doitFiltrerParEtatEtParType() {
        // Arrange
        traiter(cle(TypeAnomalie.SAISIE_INCOHERENTE), EtatAnomalie.EXCLUE, MAINTENANT);

        // Act
        AnomaliesPilotageVue exclues = banc.anomalies().traiter(requete(Optional.of("SAISIE_INCOHERENTE"), Optional.of("EXCLUE")));

        // Assert
        assertThat(exclues.page().elements()).singleElement().extracting(AnomalieVue::etat).isEqualTo(EtatAnomalie.EXCLUE);
        assertThat(banc.anomalies().traiter(requete(Optional.of("CORRECTIONS_REPETEES"), Optional.of("EXCLUE"))).page().elements())
                .isEmpty();
    }

    @Test
    void doitPaginerLesAnomalies() {
        // Arrange
        AnomaliesRequete deuxieme = new AnomaliesRequete(banc.locataire, new AnomaliesRequete.Filtres(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(2, 1));

        // Act
        AnomaliesPilotageVue vue = banc.anomalies().traiter(deuxieme);

        // Assert
        assertThat(vue.page().elements()).singleElement().extracting(anomalie -> anomalie.anomalie().type())
                .isEqualTo(TypeAnomalie.CORRECTIONS_REPETEES);
        assertThat(vue.page().total()).isEqualTo(2);
    }

    @Test
    void doitRefuserUnTypeInconnu() {
        // Act & Assert
        assertThatThrownBy(() -> banc.anomalies().traiter(requete(Optional.of("METEO"), Optional.empty())))
                .isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code()).isEqualTo("pilotage.anomalies.type-invalide");
    }

    @Test
    void doitRefuserUnEtatInconnu() {
        // Act & Assert
        assertThatThrownBy(() -> banc.anomalies().traiter(requete(Optional.empty(), Optional.of("OUVERTE"))))
                .isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code()).isEqualTo("pilotage.anomalie.decision-invalide");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 31})
    void doitRefuserUnPremierJourFuturOuHorsFenetre(int joursAvant) {
        // Arrange
        AnomaliesRequete requete = new AnomaliesRequete(banc.locataire, new AnomaliesRequete.Filtres(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.of(BancAnomalies.AUJOURDHUI.minusDays(joursAvant))), new Pagination(1, 20));

        // Act & Assert
        assertThatThrownBy(() -> banc.anomalies().traiter(requete)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code()).isEqualTo("pilotage.anomalies.depuis-invalide");
    }

    @Test
    void doitNExaminerQueLeSiteDemandeEtRefuserUnSiteIlLisible() {
        // Arrange
        banc.limiter("pilotage.anomalies.lire", banc.cafeteria);

        // Act
        ResultatAnomalies cafeteria = banc.calcul().anomalies(banc.locataire, Optional.of(banc.cafeteria), BancAnomalies.AUJOURDHUI);

        // Assert
        assertThat(cafeteria.anomalies()).isEmpty();
        assertThat(cafeteria.sites()).extracting(SitePilotageVue::id).containsExactly(banc.cafeteria);
        assertThatThrownBy(() -> banc.calcul().anomalies(banc.locataire, Optional.of(banc.camp), BancAnomalies.AUJOURDHUI))
                .isInstanceOf(SitePilotageIntrouvable.class);
    }

    @Test
    void doitTairUnDetecteurDontLaSourceNEstPasLisibleSurLeSite() {
        // Arrange
        banc.limiter(DetecteurAnomalies.LECTURE_PRODUCTION, banc.cafeteria);

        // Act
        ResultatAnomalies resultat = banc.calcul().anomalies(banc.locataire, Optional.empty(), HIER);

        // Assert
        assertThat(resultat.anomalies()).extracting(vue -> vue.anomalie().type()).containsExactly(TypeAnomalie.CORRECTIONS_REPETEES);
    }

    @Test
    void doitSauterUnDetecteurDesactiveEtSignalerUnDetecteurEnEchec() {
        // Arrange
        ParametresAnomalies parametres = ParametresAnomalies.parDefaut(banc.locataire);
        parametres.remplacer(ParametresAnomalies.saisis(List.of(new ReglageAnomalie(TypeAnomalie.CORRECTIONS_REPETEES, false, 3, 24))),
                new Modification(VersionAgregat.INITIALE, PILOTE, MAINTENANT));
        banc.parametres.enregistrer(parametres, VersionAgregat.INITIALE);
        banc.presencesEnPanne = true;

        // Act
        ResultatAnomalies resultat = banc.calcul().anomalies(banc.locataire, Optional.empty(), HIER);

        // Assert
        assertThat(resultat.anomalies()).isEmpty();
        assertThat(resultat.indisponibles()).containsExactlyInAnyOrder("presences-hors-norme", "saisies-incoherentes");
    }

    @Test
    void doitAjouterLeTraitementDUneAnomalieLisible() {
        // Arrange
        String cle = cle(TypeAnomalie.SAISIE_INCOHERENTE);

        // Act
        banc.traiter().traiter(new TraiterAnomalieCommande(banc.locataire, new TraiterAnomalieCommande.Traitement(Optional.of(cle),
                Optional.of(banc.camp), Optional.of("JUSTIFIEE"), Optional.of("Repas servi à l'équipe de nuit, non pointée")), PILOTE));

        // Assert
        assertThat(banc.traitements.ajoutes).singleElement().satisfies(traitement -> {
            assertThat(traitement.cible()).isEqualTo(new TraitementAnomalie.Cible(cle, banc.camp));
            assertThat(traitement.decision()).isEqualTo(EtatAnomalie.JUSTIFIEE);
            assertThat(traitement.motif()).contains("Repas servi à l'équipe de nuit, non pointée");
            assertThat(traitement.auteur()).isEqualTo(PILOTE);
            assertThat(traitement.le()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void doitTenirPourIntrouvableUneAnomalieInconnue() {
        // Arrange
        TraiterAnomalieCommande inconnue = new TraiterAnomalieCommande(banc.locataire, new TraiterAnomalieCommande.Traitement(
                Optional.of("INCONNUE"), Optional.of(banc.camp), Optional.of("PRISE_EN_CHARGE"), Optional.empty()), PILOTE);

        // Act
        Throwable echec = catchThrowable(() -> banc.traiter().traiter(inconnue));

        // Assert
        assertThat(echec).isInstanceOf(AnomalieIntrouvable.class);
        assertThat(banc.traitements.ajoutes).isEmpty();
    }

    @Test
    void doitTenirPourIntrouvableUneAnomalieDUnSiteHorsPortee() {
        // Arrange
        String cle = cle(TypeAnomalie.SAISIE_INCOHERENTE);
        TraiterAnomalieCommande connue = new TraiterAnomalieCommande(banc.locataire, new TraiterAnomalieCommande.Traitement(
                Optional.of(cle), Optional.of(banc.camp), Optional.of("PRISE_EN_CHARGE"), Optional.empty()), PILOTE);
        banc.limiter("pilotage.anomalies.traiter", banc.cafeteria);

        // Act
        Throwable echec = catchThrowable(() -> banc.traiter().traiter(connue));

        // Assert
        assertThat(echec).isInstanceOf(AnomalieIntrouvable.class);
        assertThat(banc.traitements.ajoutes).isEmpty();
    }

    @Test
    void doitExigerLaCleLeSiteEtUneDecisionValide() {
        // Arrange
        TraiterAnomalieCommande vide = new TraiterAnomalieCommande(banc.locataire, new TraiterAnomalieCommande.Traitement(
                Optional.of(" "), Optional.empty(), Optional.of("A_REVOIR"), Optional.empty()), PILOTE);

        // Act & Assert
        assertThatThrownBy(() -> banc.traiter().traiter(vide)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs()).isEqualTo(List.of(
                        new ErreurChamp("cle", "pilotage.anomalie.champ-requis"), new ErreurChamp("siteId", "pilotage.anomalie.champ-requis"),
                        new ErreurChamp("decision", "pilotage.anomalie.decision-invalide")));
    }

    @Test
    void doitLireLesParametresParDefautALaVersionZero() {
        // Act
        ParametresAnomaliesVue vue = banc.lire().traiter(new LireParametresAnomaliesRequete(banc.locataire));

        // Assert
        assertThat(vue.version()).isZero();
        assertThat(vue.reglages()).extracting(ReglageAnomalie::type).containsExactly(TypeAnomalie.values());
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLue() {
        // Arrange
        RemplacerParametresAnomaliesCommande commande = new RemplacerParametresAnomaliesCommande(banc.locataire, VersionAgregat.INITIALE,
                List.of(new RemplacerParametresAnomaliesCommande.ReglageSaisi(Optional.of("MODIFICATION_TARDIVE"), Optional.of(false),
                        Optional.of(7), Optional.of(0))), PILOTE);

        // Act
        VersionAnomaliesVue version = banc.remplacer().traiter(commande);

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.lire().traiter(new LireParametresAnomaliesRequete(banc.locataire)).reglages())
                .contains(new ReglageAnomalie(TypeAnomalie.MODIFICATION_TARDIVE, false, 7, 0));
        assertThatThrownBy(() -> banc.remplacer().traiter(commande)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitSignalerChaqueReglageInvalideParSonRang() {
        // Arrange
        RemplacerParametresAnomaliesCommande commande = new RemplacerParametresAnomaliesCommande(banc.locataire, VersionAgregat.INITIALE,
                List.of(new RemplacerParametresAnomaliesCommande.ReglageSaisi(Optional.of("CORRECTIONS_REPETEES"), Optional.of(true),
                                Optional.of(99), Optional.of(24)),
                        new RemplacerParametresAnomaliesCommande.ReglageSaisi(Optional.empty(), Optional.empty(), Optional.empty(),
                                Optional.empty())), PILOTE);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs()).isEqualTo(List.of(
                        new ErreurChamp("reglages[0].seuil", ReglageAnomalie.SEUIL_INVALIDE),
                        new ErreurChamp("reglages[1].type", "pilotage.anomalies.type-invalide"),
                        new ErreurChamp("reglages[1].actif", "pilotage.anomalies.actif-requis"),
                        new ErreurChamp("reglages[1].seuil", ReglageAnomalie.SEUIL_INVALIDE),
                        new ErreurChamp("reglages[1].fenetre", ReglageAnomalie.FENETRE_INVALIDE)));
    }

    @Test
    void doitRefuserUneConfigurationLimiteeADesSites() {
        // Arrange
        banc.limiter("pilotage.anomalies.configurer", banc.camp);
        RemplacerParametresAnomaliesCommande commande = new RemplacerParametresAnomaliesCommande(banc.locataire, VersionAgregat.INITIALE,
                List.of(), PILOTE);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande)).isInstanceOf(ParametresAnomaliesHorsPortee.class);
    }

    @Test
    void doitAlerterDesAnomaliesAExaminerDuSiteAvecLeurTypeEnPremierFacteur() {
        // Arrange
        traiter(cle(TypeAnomalie.CORRECTIONS_REPETEES), EtatAnomalie.PRISE_EN_CHARGE, MAINTENANT);
        SourceAnomalies source = new SourceAnomalies(banc.calcul());
        ContexteAlertes contexte = new ContexteAlertes(banc.locataire, List.of(banc.siteCamp()), BancAnomalies.AUJOURDHUI,
                ParametresAlertes.parDefaut(banc.locataire), Map.of());

        // Act
        List<Alerte> alertes = source.alertes(contexte);

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.type()).isEqualTo(TypeAlerte.ANOMALIE);
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(alerte.objet().nature()).isEqualTo(NatureObjetAlerte.ANOMALIE);
            assertThat(alerte.objet().nom()).isEqualTo("Dîner");
            assertThat(alerte.echeance()).contains(HIER);
            assertThat(alerte.facteurs().getFirst()).isEqualTo(new Alerte.Facteur("TYPE_ANOMALIE", "SAISIE_INCOHERENTE"));
        });
        assertThat(source.code()).isEqualTo("anomalies");
        assertThat(source.permissions()).containsExactly("pilotage.anomalies.lire");
    }
}
