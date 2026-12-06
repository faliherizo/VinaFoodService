package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AuteursAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ContexteDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurCorrectionsRepetees;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurModificationsTardives;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPortionsHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPresencesHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurSaisiesIncoherentes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FenetreDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ObjetsSaisis;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAnomalies;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Détecteurs d'anomalies (VF-31, EF-63, ADR 0155) : chacun lit le port publié de sa source sur un site et publie ses facteurs
 * (ADR 0104) — corrections répétées, présences et portions hors norme, saisies incohérentes, modifications tardives.
 */
class DetecteursAnomaliesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate AVANT_HIER = BancAnomalies.AUJOURDHUI.minusDays(2);

    private final BancAnomalies banc = new BancAnomalies();

    private ContexteDetection contexte(TypeAnomalie type) {
        return contexte(type.reglageParDefaut());
    }

    private ContexteDetection contexte(ReglageAnomalie reglage) {
        return new ContexteDetection(banc.locataire, List.of(banc.siteCamp()), new FenetreDetection(BancAnomalies.AUJOURDHUI.minusDays(13),
                BancAnomalies.AUJOURDHUI, MAINTENANT, ZoneOffset.UTC), reglage, new ReferencesDetection(() -> banc.objets()
                .libelles(banc.locataire)));
    }

    private void saisir(LocalDate jour, int valeur, Acteur auteur, Instant le) {
        banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRESENCE, jour, banc.diner, Optional.of(valeur), auteur, le));
    }

    private static Map<String, String> facteurs(Anomalie anomalie) {
        return anomalie.facteurs().stream().collect(Collectors.toMap(Alerte.Facteur::code, Alerte.Facteur::valeur));
    }

    @Test
    void doitSignalerUneSaisieCorrigeeQuatreFoisEnDeuxHeuresAvecSesFacteurs() {
        // Arrange
        banc.roles.put(BancAnomalies.CHEF, List.of("Chef de cuisine"));
        banc.roles.put(BancAnomalies.COMMIS, List.of("Commis", "Chef de cuisine"));
        int[] valeurs = {143, 310, 145, 310, 310};
        IntStream.range(0, valeurs.length).forEach(rang -> saisir(AVANT_HIER, valeurs[rang], rang == 2 ? BancAnomalies.COMMIS
                : BancAnomalies.CHEF, MAINTENANT.minusSeconds(10_800).plusSeconds(rang * 1_500L)));

        // Act
        List<Anomalie> anomalies = new DetecteurCorrectionsRepetees(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.CORRECTIONS_REPETEES));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.type()).isEqualTo(TypeAnomalie.CORRECTIONS_REPETEES);
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(anomalie.jour()).isEqualTo(AVANT_HIER);
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRESENCE);
            assertThat(anomalie.objet().nom()).isEqualTo("Dîner");
            assertThat(anomalie.objet().cle()).isEqualTo(banc.objet(banc.camp, AVANT_HIER, banc.diner));
            assertThat(anomalie.faussees()).isEqualTo(NatureObjetAnomalie.PRESENCE.faussees());
            assertThat(facteurs(anomalie)).containsEntry("CORRECTIONS", "4").containsEntry("SEUIL_CORRECTIONS", "3")
                    .containsEntry("FENETRE_HEURES", "24").containsEntry("VALEURS", "143 → 310 → 145 → 310 → 310")
                    .containsEntry("AUTEURS", "2").containsEntry("ROLES_AUTEURS", "Chef de cuisine, Commis")
                    .containsEntry("PREMIERE_SAISIE", "2026-12-05T12:00:00Z").containsEntry("DERNIERE_SAISIE", "2026-12-05T13:40:00Z");
        });
    }

    @Test
    void doitNeCompterQueLesSaisiesDeLaRafaleSansCellesQuiLaPrecedentOuLaSuivent() {
        // Arrange
        saisir(AVANT_HIER, 120, BancAnomalies.CHEF, MAINTENANT.minusSeconds(259_200));
        int[] valeurs = {143, 310, 145, 310};
        IntStream.range(0, valeurs.length).forEach(rang -> saisir(AVANT_HIER, valeurs[rang], BancAnomalies.CHEF,
                MAINTENANT.minusSeconds(172_800).plusSeconds(rang * 600L)));
        saisir(AVANT_HIER, 150, BancAnomalies.CHEF, MAINTENANT.minusSeconds(3_600));

        // Act
        List<Anomalie> anomalies = new DetecteurCorrectionsRepetees(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.CORRECTIONS_REPETEES));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> assertThat(facteurs(anomalie))
                .containsEntry("CORRECTIONS", "3").containsEntry("VALEURS", "143 → 310 → 145 → 310"));
    }

    @Test
    void doitIgnorerLesRafalesSousLeSeuilAnterieuresALaFenetreOuDUneSaisieInconnue() {
        // Arrange
        Instant ancien = Instant.parse("2026-11-21T10:00:00Z");
        IntStream.range(0, 5).forEach(rang -> saisir(LocalDate.of(2026, 11, 21), 150, BancAnomalies.CHEF, ancien.plusSeconds(rang * 60L)));
        IntStream.range(0, 3).forEach(rang -> saisir(AVANT_HIER, 150, BancAnomalies.CHEF, MAINTENANT.minusSeconds(rang * 60L)));
        IntStream.range(0, 6).forEach(rang -> banc.saisies.get(banc.camp).add(new SaisiePilotageVue("approvisionnement.reception",
                "bon-1", Optional.empty(), Optional.empty(), BancAnomalies.CHEF, MAINTENANT.minusSeconds(rang * 60L))));

        // Act
        List<Anomalie> anomalies = new DetecteurCorrectionsRepetees(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.CORRECTIONS_REPETEES));

        // Assert
        assertThat(anomalies).isEmpty();
        assertThat(banc.lecturesRoles).isEmpty();
    }

    @Test
    void doitSignalerDesCorrectionsSansValeurNiRoleEtDaterParLInstantSansJour() {
        // Arrange
        IntStream.range(0, 4).forEach(rang -> banc.saisies.computeIfAbsent(banc.camp, cle -> new ArrayList<>())
                .add(new SaisiePilotageVue(BancAnomalies.PRODUCTION, "lot-sans-repas", Optional.empty(), Optional.empty(),
                        BancAnomalies.CHEF, MAINTENANT.minusSeconds(rang * 60L))));

        // Act
        List<Anomalie> anomalies = new DetecteurCorrectionsRepetees(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.CORRECTIONS_REPETEES));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.jour()).isEqualTo(BancAnomalies.AUJOURDHUI);
            assertThat(anomalie.objet().nom()).isEqualTo("lot-sans-repas");
            assertThat(facteurs(anomalie)).doesNotContainKeys("VALEURS", "ROLES_AUTEURS").containsEntry("AUTEURS", "1");
        });
    }

    @Test
    void doitTairLesRolesAuDelaDuNombreDeLecteursAdmis() {
        // Arrange
        Set<Acteur> foule = IntStream.rangeClosed(0, RolesActeurs.ACTEURS_MAX).mapToObj(rang -> new Acteur("p" + rang))
                .collect(Collectors.toSet());

        // Act
        Map<Acteur, List<String>> roles = banc.auteurs().lire(banc.locataire, foule);

        // Assert
        assertThat(roles).isEmpty();
        assertThat(banc.lecturesRoles).isEmpty();
    }

    @Test
    void doitSignalerUneModificationTardiveEtSaCorrection() {
        // Arrange
        LocalDate ilYaDixJours = BancAnomalies.AUJOURDHUI.minusDays(10);
        banc.roles.put(BancAnomalies.CHEF, List.of("Chef de cuisine"));
        saisir(ilYaDixJours, 150, BancAnomalies.CHEF, Instant.parse("2026-11-25T20:00:00Z"));
        saisir(ilYaDixJours, 151, BancAnomalies.CHEF, MAINTENANT.minusSeconds(3_600));

        // Act
        List<Anomalie> anomalies = new DetecteurModificationsTardives(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.MODIFICATION_TARDIVE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(anomalie.jour()).isEqualTo(ilYaDixJours);
            assertThat(anomalie.cle()).endsWith(":2026-12-05T14:00:00Z");
            assertThat(facteurs(anomalie)).containsEntry("JOUR_CONCERNE", "2026-11-25").containsEntry("DELAI_JOURS", "10")
                    .containsEntry("SEUIL_JOURS", "3").containsEntry("CORRECTION", "true").containsEntry("VALEUR", "151")
                    .containsEntry("ROLES_AUTEURS", "Chef de cuisine").containsEntry("SAISIE_LE", "2026-12-05T14:00:00Z");
        });
    }

    @Test
    void doitSignalerUnePremiereSaisieTardiveSansValeurNiRole() {
        // Arrange
        banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRODUCTION, BancAnomalies.AUJOURDHUI.minusDays(5), banc.souper,
                Optional.empty(), BancAnomalies.COMMIS, MAINTENANT));
        saisir(BancAnomalies.AUJOURDHUI.minusDays(1), 150, BancAnomalies.CHEF, MAINTENANT);
        banc.saisies.get(banc.camp).add(new SaisiePilotageVue(BancAnomalies.PRESENCE, "sans-jour", Optional.empty(), Optional.empty(),
                BancAnomalies.CHEF, MAINTENANT));
        banc.saisies.get(banc.camp).add(new SaisiePilotageVue("approvisionnement.reception", "bon-1",
                Optional.of(LocalDate.of(2026, 1, 1)), Optional.empty(), BancAnomalies.CHEF, MAINTENANT));

        // Act
        List<Anomalie> anomalies = new DetecteurModificationsTardives(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.MODIFICATION_TARDIVE));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.INFORMATION);
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRODUCTION);
            assertThat(anomalie.objet().nom()).isEqualTo("Souper");
            assertThat(facteurs(anomalie)).containsEntry("CORRECTION", "false").doesNotContainKeys("VALEUR", "ROLES_AUTEURS");
        });
    }

    @Test
    void doitNeRienSignalerSansSaisieTardive() {
        // Arrange
        saisir(BancAnomalies.AUJOURDHUI, 150, BancAnomalies.CHEF, MAINTENANT);

        // Act
        List<Anomalie> anomalies = new DetecteurModificationsTardives(banc.lecteurSaisies(), banc.auteurs())
                .detecter(contexte(TypeAnomalie.MODIFICATION_TARDIVE));

        // Assert
        assertThat(anomalies).isEmpty();
        assertThat(banc.lecturesRoles).isEmpty();
    }

    @Test
    void doitSignalerUnePresenceHorsNormeAvecSaNormeEtSonScore() {
        // Arrange
        banc.historique(banc.presences, banc.camp, banc.diner, 60);
        banc.presences.get(banc.camp).removeIf(valeur -> valeur.jour().equals(AVANT_HIER));
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(AVANT_HIER, banc.diner, BigDecimal.valueOf(310)));

        // Act
        List<Anomalie> anomalies = new DetecteurPresencesHorsNorme(banc.lecteurPresences())
                .detecter(contexte(TypeAnomalie.ECART_HORS_NORME));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(anomalie.jour()).isEqualTo(AVANT_HIER);
            assertThat(anomalie.cle()).endsWith(":norme");
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRESENCE);
            assertThat(facteurs(anomalie)).containsEntry("VALEUR", "310").containsEntry("MEDIANE", "146")
                    .containsEntry("DISPERSION", "3").containsEntry("SEUIL_SCORE", "3.5").containsEntry("OBSERVATIONS", "56")
                    .containsEntry("FENETRE_JOURS", "56").containsKeys("SCORE_ROBUSTE", "BORNE_BASSE", "BORNE_HAUTE");
        });
    }

    @Test
    void doitSignalerDesPortionsServiesHorsNormeEtIgnorerLesJoursNonExamines() {
        // Arrange
        banc.historique(banc.portions, banc.camp, banc.souper, 40);
        banc.portions.get(banc.camp).removeIf(valeur -> valeur.jour().equals(LocalDate.of(2026, 11, 1)));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(LocalDate.of(2026, 11, 1), banc.souper, BigDecimal.valueOf(900)));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(BancAnomalies.AUJOURDHUI, banc.souper, BigDecimal.valueOf(40)));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(BancAnomalies.AUJOURDHUI, banc.souper, BigDecimal.valueOf(20)));

        // Act
        List<Anomalie> anomalies = new DetecteurPortionsHorsNorme(banc.lecteurPortions())
                .detecter(contexte(TypeAnomalie.ECART_HORS_NORME));

        // Assert
        assertThat(anomalies).singleElement().satisfies(anomalie -> {
            assertThat(anomalie.jour()).isEqualTo(BancAnomalies.AUJOURDHUI);
            assertThat(anomalie.objet().nature()).isEqualTo(NatureObjetAnomalie.PRODUCTION);
            assertThat(facteurs(anomalie)).containsEntry("VALEUR", "60");
        });
    }

    @Test
    void doitSignalerDesPortionsServiesSansPresenceOuTropNombreusesParConvive() {
        // Arrange
        LocalDate hier = BancAnomalies.AUJOURDHUI.minusDays(1);
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(hier, banc.diner, BigDecimal.ZERO));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(hier, banc.diner, BigDecimal.valueOf(20)));
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(hier, banc.souper, BigDecimal.TEN));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(hier, banc.souper, BigDecimal.valueOf(45)));
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(AVANT_HIER, banc.souper, BigDecimal.TEN));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(AVANT_HIER, banc.souper, BigDecimal.valueOf(30)));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(AVANT_HIER, banc.diner, BigDecimal.valueOf(30)));

        // Act
        List<Anomalie> anomalies = new DetecteurSaisiesIncoherentes(new DetecteurSaisiesIncoherentes.Sources(banc.lecteurPresences(),
                banc.lecteurPortions())).detecter(contexte(TypeAnomalie.SAISIE_INCOHERENTE));

        // Assert
        assertThat(anomalies).hasSize(2).allSatisfy(anomalie -> assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.CRITIQUE));
        assertThat(anomalies).filteredOn(anomalie -> anomalie.objet().nom().equals("Dîner")).singleElement()
                .satisfies(anomalie -> assertThat(facteurs(anomalie)).containsEntry("REGLE", "PORTIONS_SANS_PRESENCE")
                        .containsEntry("PRESENCES", "0").containsEntry("PORTIONS_SERVIES", "20").doesNotContainKey("PORTIONS_PAR_CONVIVE"));
        assertThat(anomalies).filteredOn(anomalie -> anomalie.objet().nom().equals("Souper")).singleElement()
                .satisfies(anomalie -> assertThat(facteurs(anomalie)).containsEntry("REGLE", "PORTIONS_PAR_CONVIVE")
                        .containsEntry("PORTIONS_PAR_CONVIVE", "4.5").containsEntry("SEUIL_PORTIONS_PAR_CONVIVE", "4"));
    }

    @Test
    void doitTenirAucunePortionSansPresencePourCoherente() {
        // Arrange
        LocalDate hier = BancAnomalies.AUJOURDHUI.minusDays(1);
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(hier, banc.diner, BigDecimal.ZERO));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(hier, banc.diner, BigDecimal.ZERO));

        // Act
        List<Anomalie> anomalies = new DetecteurSaisiesIncoherentes(new DetecteurSaisiesIncoherentes.Sources(banc.lecteurPresences(),
                banc.lecteurPortions())).detecter(contexte(TypeAnomalie.SAISIE_INCOHERENTE));

        // Assert
        assertThat(anomalies).isEmpty();
    }

    @Test
    void doitPublierLeCodeLeTypeEtLesPermissionsDeChaqueDetecteur() {
        // Act
        List<DetecteurAnomalies> detecteurs = banc.detecteurs();

        // Assert
        assertThat(detecteurs).extracting(DetecteurAnomalies::code).containsExactly("corrections-repetees", "presences-hors-norme",
                "portions-hors-norme", "saisies-incoherentes", "modifications-tardives");
        assertThat(detecteurs).extracting(DetecteurAnomalies::type).containsExactly(TypeAnomalie.CORRECTIONS_REPETEES,
                TypeAnomalie.ECART_HORS_NORME, TypeAnomalie.ECART_HORS_NORME, TypeAnomalie.SAISIE_INCOHERENTE,
                TypeAnomalie.MODIFICATION_TARDIVE);
        assertThat(detecteurs).extracting(DetecteurAnomalies::permissions).containsExactly(Set.of(),
                Set.of(DetecteurAnomalies.LECTURE_PREVISION), Set.of(DetecteurAnomalies.LECTURE_PRODUCTION),
                Set.of(DetecteurAnomalies.LECTURE_PREVISION, DetecteurAnomalies.LECTURE_PRODUCTION), Set.of());
    }

    @Test
    void doitNommerUnObjetParLeRepasDeSaCleSinonParSaCle() {
        // Arrange
        Map<UUID, String> libelles = Map.of(banc.diner, "Dîner");

        // Act
        Anomalie.Objet inconnu = ObjetsSaisis.objet(NatureObjetAnomalie.PRESENCE, "site|jour|" + UUID.randomUUID(), libelles);

        // Assert
        assertThat(inconnu.nom()).startsWith("site|jour|");
        assertThat(ObjetsSaisis.objet(NatureObjetAnomalie.COMPTE, "prise|farine", libelles).nom()).isEqualTo("prise|farine");
        assertThat(ObjetsSaisis.objet(NatureObjetAnomalie.PRESENCE, "s|j|" + banc.diner, libelles).nom()).isEqualTo("Dîner");
        assertThat(AuteursAnomalies.joints(List.of(BancAnomalies.CHEF), Map.of())).isEmpty();
    }

    @Test
    void doitNExaminerQueLesJoursDeLaFenetre() {
        // Arrange
        FenetreDetection fenetre = contexte(TypeAnomalie.ECART_HORS_NORME).fenetre();

        // Act
        boolean demain = fenetre.examine(BancAnomalies.AUJOURDHUI.plusDays(1));

        // Assert
        assertThat(demain).isFalse();
        assertThat(fenetre.examine(BancAnomalies.AUJOURDHUI.minusDays(14))).isFalse();
        assertThat(fenetre.examine(BancAnomalies.AUJOURDHUI)).isTrue();
    }
}
