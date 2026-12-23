package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AnomalieIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ExportAnomaliesTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAnomaliesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueCorrectionsRepetees;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueEcartRobuste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AnalyseFaussee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EcranAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.UniteSeuil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Domaine des anomalies de saisie (VF-31, EF-63) : catalogue des types et de leurs bornes, réglages et paramètres versionnés,
 * score robuste, rafales de corrections, gravité, traitements en ajout seul, natures des données visées.
 */
class AnomaliesDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur PILOTE = new Acteur("pilote");
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final UUID CAMP = UUID.randomUUID();

    @Test
    void doitPublierLeCatalogueDesTypesEtLeursReglagesParDefaut() {
        // Act
        List<ReglageAnomalie> parDefaut = Stream.of(TypeAnomalie.values()).map(TypeAnomalie::reglageParDefaut).toList();

        // Assert
        assertThat(parDefaut).extracting(ReglageAnomalie::seuil).containsExactly(3, 35, 4, 3, 0, 0, 5, 10, 2, 5);
        assertThat(parDefaut).extracting(ReglageAnomalie::fenetre).containsExactly(24, 56, 0, 0, 0, 0, 0, 0, 0, 0);
        assertThat(parDefaut).allMatch(ReglageAnomalie::estActif);
        assertThat(TypeAnomalie.SAISIE_INCOHERENTE.fenetre()).isEqualTo(BornesSeuil.SANS_OBJET);
        assertThat(TypeAnomalie.ECART_HORS_NORME.seuil().unite()).isEqualTo(UniteSeuil.DIXIEMES);
        assertThat(TypeAnomalie.parNom("MODIFICATION_TARDIVE")).contains(TypeAnomalie.MODIFICATION_TARDIVE);
        assertThat(TypeAnomalie.parNom("DOUBLON")).isEmpty();
    }

    @Test
    void doitRefuserUnSeuilEtUneFenetreHorsDeLeursBornes() {
        // Act & Assert
        assertThatThrownBy(() -> new ReglageAnomalie(TypeAnomalie.CORRECTIONS_REPETEES, true, 1, 169))
                .isInstanceOf(ValidationEchouee.class).extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("seuil", ReglageAnomalie.SEUIL_INVALIDE),
                        new ErreurChamp("fenetre", ReglageAnomalie.FENETRE_INVALIDE)));
    }

    @Test
    void doitRefuserUneFenetreAUnTypeQuiNEnAPas() {
        // Act & Assert
        assertThatThrownBy(() -> new ReglageAnomalie(TypeAnomalie.MODIFICATION_TARDIVE, false, 3, 1))
                .isInstanceOf(ValidationEchouee.class).extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("fenetre", ReglageAnomalie.FENETRE_INVALIDE)));
    }

    @Test
    void doitCompleterLesParametresParDefautALaVersionZero() {
        // Act
        ParametresAnomalies parametres = ParametresAnomalies.parDefaut(LOCATAIRE);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(LOCATAIRE);
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(parametres.reglages()).extracting(ReglageAnomalie::type).containsExactly(TypeAnomalie.values());
        assertThat(parametres.reglage(TypeAnomalie.ECART_HORS_NORME)).isEqualTo(TypeAnomalie.ECART_HORS_NORME.reglageParDefaut());
    }

    @Test
    void doitRefuserUnTypeRegleDeuxFois() {
        // Arrange
        List<ReglageAnomalie> saisis = List.of(TypeAnomalie.CORRECTIONS_REPETEES.reglageParDefaut(),
                new ReglageAnomalie(TypeAnomalie.CORRECTIONS_REPETEES, false, 5, 12));

        // Act & Assert
        assertThatThrownBy(() -> ParametresAnomalies.saisis(saisis)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("reglages", ParametresAnomalies.TYPE_EN_DOUBLE)));
    }

    @Test
    void doitRemplacerLesReglagesSurLaVersionLueEtCompleterLesTypesOmis() {
        // Arrange
        ParametresAnomalies parametres = ParametresAnomalies.parDefaut(LOCATAIRE);
        ReglageAnomalie inactif = new ReglageAnomalie(TypeAnomalie.ECART_HORS_NORME, false, 50, 30);

        // Act
        parametres.remplacer(ParametresAnomalies.saisis(List.of(inactif)), new Modification(VersionAgregat.INITIALE, PILOTE, LE));

        // Assert
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
        assertThat(parametres.revision().auteur()).contains(PILOTE);
        assertThat(parametres.reglage(TypeAnomalie.ECART_HORS_NORME)).isEqualTo(inactif);
        assertThat(parametres.reglage(TypeAnomalie.CORRECTIONS_REPETEES)).isEqualTo(TypeAnomalie.CORRECTIONS_REPETEES.reglageParDefaut());
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresAnomalies parametres = ParametresAnomalies.parDefaut(LOCATAIRE);

        // Act & Assert
        assertThatThrownBy(() -> parametres.remplacer(Map.of(), new Modification(new VersionAgregat(2), PILOTE, LE)))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitTrouverUneValeurHorsNormeEtPublierSaNorme() {
        // Arrange
        List<BigDecimal> historique = nombres(140, 143, 146, 149, 152, 140, 143, 146);

        // Act
        Optional<PolitiqueEcartRobuste.Ecart> ecart = PolitiqueEcartRobuste.evaluer(historique, BigDecimal.valueOf(310),
                new BigDecimal("3.5"));

        // Assert
        assertThat(ecart).hasValueSatisfying(trouve -> {
            assertThat(trouve.valeur()).isEqualByComparingTo("310");
            assertThat(trouve.norme().mediane()).isEqualByComparingTo("144.5");
            assertThat(trouve.norme().dispersion()).isEqualByComparingTo("3");
            assertThat(trouve.norme().borneBasse()).isEqualByComparingTo("128.9");
            assertThat(trouve.norme().borneHaute()).isEqualByComparingTo("160.1");
            assertThat(trouve.norme().observations()).isEqualTo(8);
            assertThat(trouve.score()).isEqualByComparingTo("37.21");
        });
    }

    @Test
    void doitNeRienSignalerDansLaNorme() {
        // Act
        Optional<PolitiqueEcartRobuste.Ecart> ecart = PolitiqueEcartRobuste.evaluer(nombres(140, 143, 146, 149, 152, 140, 143),
                BigDecimal.valueOf(150), new BigDecimal("3.5"));

        // Assert
        assertThat(ecart).isEmpty();
    }

    @Test
    void doitNeRienEvaluerSansAssezDObservations() {
        // Act
        Optional<PolitiqueEcartRobuste.Ecart> ecart = PolitiqueEcartRobuste.evaluer(nombres(140, 143, 146, 149, 152, 140),
                BigDecimal.valueOf(900), new BigDecimal("3.5"));

        // Assert
        assertThat(ecart).isEmpty();
    }

    @Test
    void doitBornerLaDispersionDUnHistoriqueConstantEtLaBorneBasseAZero() {
        // Act
        Optional<PolitiqueEcartRobuste.Ecart> ecart = PolitiqueEcartRobuste.evaluer(nombres(2, 2, 2, 2, 2, 2, 2), BigDecimal.valueOf(30),
                new BigDecimal("3.5"));

        // Assert
        assertThat(ecart).hasValueSatisfying(trouve -> {
            assertThat(trouve.norme().dispersion()).isEqualByComparingTo("1");
            assertThat(trouve.norme().borneBasse()).isEqualByComparingTo("0");
            assertThat(trouve.score()).isEqualByComparingTo("18.89");
        });
    }

    @ParameterizedTest
    @CsvSource({"7.00, CRITIQUE", "-7.00, CRITIQUE", "6.99, AVERTISSEMENT", "-3.50, AVERTISSEMENT"})
    void doitGraduerUnEcartSelonLeDoubleDuSeuil(String score, GraviteAlerte attendue) {
        // Arrange
        PolitiqueEcartRobuste.Norme norme = new PolitiqueEcartRobuste.Norme(BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.TEN, 7);

        // Act
        GraviteAlerte gravite = PolitiqueEcartRobuste.gravite(new PolitiqueEcartRobuste.Ecart(BigDecimal.ONE, norme, new BigDecimal(score)),
                new BigDecimal("3.5"));

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @Test
    void doitRetenirLaRafaleLaPlusFournieDansLaFenetreGlissante() {
        // Arrange
        List<Instant> instants = List.of(LE, LE.plusSeconds(3_600), LE.plus(Duration.ofHours(30)), LE.plus(Duration.ofHours(31)),
                LE.plus(Duration.ofHours(32)), LE.plus(Duration.ofHours(33)));

        // Act
        Optional<PolitiqueCorrectionsRepetees.Rafale> rafale = PolitiqueCorrectionsRepetees.rafale(instants, Duration.ofHours(24), 3);

        // Assert
        assertThat(rafale).contains(new PolitiqueCorrectionsRepetees.Rafale(LE.plus(Duration.ofHours(30)), LE.plus(Duration.ofHours(33)), 4));
        assertThat(rafale.orElseThrow().corrections()).isEqualTo(3);
    }

    @Test
    void doitGarderLaPremiereRafaleEnCasDEgalite() {
        // Arrange
        List<Instant> instants = List.of(LE, LE.plusSeconds(60), LE.plus(Duration.ofHours(10)), LE.plus(Duration.ofHours(10)).plusSeconds(60));

        // Act
        Optional<PolitiqueCorrectionsRepetees.Rafale> rafale = PolitiqueCorrectionsRepetees.rafale(instants, Duration.ofHours(1), 1);

        // Assert
        assertThat(rafale).contains(new PolitiqueCorrectionsRepetees.Rafale(LE, LE.plusSeconds(60), 2));
    }

    @Test
    void doitNeRienSignalerSousLeSeuilOuSansSaisie() {
        // Act
        Optional<PolitiqueCorrectionsRepetees.Rafale> rafale = PolitiqueCorrectionsRepetees.rafale(List.of(LE, LE.plusSeconds(60)),
                Duration.ofHours(1), 2);

        // Assert
        assertThat(rafale).isEmpty();
        assertThat(PolitiqueCorrectionsRepetees.rafale(List.of(), Duration.ofHours(1), 2)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"8, CRITIQUE", "7, CRITIQUE", "6, AVERTISSEMENT"})
    void doitGraduerUneRafaleSelonLeDoubleDuSeuil(int saisies, GraviteAlerte attendue) {
        // Act
        GraviteAlerte gravite = PolitiqueCorrectionsRepetees.gravite(new PolitiqueCorrectionsRepetees.Rafale(LE, LE, saisies), 3);

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @ParameterizedTest
    @CsvSource({"9, AVERTISSEMENT", "8, INFORMATION", "4, INFORMATION"})
    void doitGraduerUneModificationTardiveATroisFoisLeDelai(long delai, GraviteAlerte attendue) {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAnomalies.tardive(delai, 3);

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @Test
    void doitTenirUneIncoherencePourCritique() {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAnomalies.incoherence();

        // Assert
        assertThat(gravite).isEqualTo(GraviteAlerte.CRITIQUE);
    }

    @Test
    void doitAccepterUnePriseEnChargeSansMotifEtNettoyerLeMotif() {
        // Act
        TraitementAnomalie prise = traitement(EtatAnomalie.PRISE_EN_CHARGE, Optional.of("   "));

        // Assert
        assertThat(prise.motif()).isEmpty();
        assertThat(traitement(EtatAnomalie.JUSTIFIEE, Optional.of("  Visite du client  ")).motif()).contains("Visite du client");
    }

    @Test
    void doitRefuserUnTraitementAExaminer() {
        // Act & Assert
        assertThatThrownBy(() -> traitement(EtatAnomalie.A_EXAMINER, Optional.empty())).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("decision", TraitementAnomalie.DECISION_INVALIDE)));
    }

    @Test
    void doitExigerUnMotifPourJustifierOuExclure() {
        // Act & Assert
        assertThatThrownBy(() -> traitement(EtatAnomalie.EXCLUE, Optional.of(" "))).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("motif", TraitementAnomalie.MOTIF_REQUIS)));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> traitement(EtatAnomalie.JUSTIFIEE, Optional.of("x".repeat(TraitementAnomalie.MOTIF_MAX + 1))))
                .isInstanceOf(ValidationEchouee.class).extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .isEqualTo(List.of(new ErreurChamp("motif", TraitementAnomalie.MOTIF_TROP_LONG)));
    }

    @Test
    void doitDistinguerLesEtatsOuvertsDeCeuxQuiExigentUnMotif() {
        // Act
        List<EtatAnomalie> ouverts = Stream.of(EtatAnomalie.values()).filter(EtatAnomalie::estOuverte).toList();

        // Assert
        assertThat(ouverts).containsExactly(EtatAnomalie.A_EXAMINER, EtatAnomalie.PRISE_EN_CHARGE);
        assertThat(Stream.of(EtatAnomalie.values()).filter(EtatAnomalie::exigeMotif)).containsExactly(EtatAnomalie.JUSTIFIEE,
                EtatAnomalie.EXCLUE);
    }

    @Test
    void doitRelierChaqueSaisieTraceeASaNatureSonEcranEtSesAnalyses() {
        // Act
        Optional<NatureObjetAnomalie> presence = NatureObjetAnomalie.deLaSaisie("prevision.presence-reelle");

        // Assert
        assertThat(presence).contains(NatureObjetAnomalie.PRESENCE);
        assertThat(NatureObjetAnomalie.PRESENCE.ecran()).isEqualTo(EcranAnomalie.PRESENCES);
        assertThat(NatureObjetAnomalie.PRESENCE.faussees()).contains(AnalyseFaussee.PREVISION_PRESENCES);
        assertThat(NatureObjetAnomalie.deLaSaisie("production.repas")).contains(NatureObjetAnomalie.PRODUCTION);
        assertThat(NatureObjetAnomalie.deLaSaisie("inventaire.compte")).contains(NatureObjetAnomalie.COMPTE);
        assertThat(NatureObjetAnomalie.COMPTE.faussees()).containsExactly(AnalyseFaussee.ECARTS_INVENTAIRE);
        assertThat(NatureObjetAnomalie.deLaSaisie("approvisionnement.reception")).isEmpty();
        assertThat(NatureObjetAnomalie.deLaSaisie("inventaire.perte")).isEmpty();
        assertThat(NatureObjetAnomalie.PERTE.ecran()).isEqualTo(EcranAnomalie.PERTES);
        assertThat(NatureObjetAnomalie.RECEPTION.ecran()).isEqualTo(EcranAnomalie.RECEPTIONS);
    }

    @Test
    void doitDeriverUneCleEtUnIdentifiantStablesDeLOccurrence() {
        // Arrange
        Anomalie anomalie = new Anomalie(new Anomalie.Constat(TypeAnomalie.CORRECTIONS_REPETEES, GraviteAlerte.AVERTISSEMENT,
                "2026-12-05T13:00:00Z"), CAMP, new Anomalie.Objet(NatureObjetAnomalie.PRESENCE, "site|2026-12-03|diner",
                "Dîner du 2026-12-03"), LocalDate.of(2026, 12, 3), List.of(new Alerte.Facteur("CORRECTIONS", "4")),
                Set.of(AnalyseFaussee.POPULARITE));

        // Act
        String cle = anomalie.cle();

        // Assert
        assertThat(cle).isEqualTo("CORRECTIONS_REPETEES:PRESENCE:site|2026-12-03|diner:2026-12-05T13:00:00Z");
        assertThat(anomalie.identifiant()).isEqualTo(UUID.nameUUIDFromBytes(cle.getBytes(StandardCharsets.UTF_8)));
        assertThat(anomalie.type()).isEqualTo(TypeAnomalie.CORRECTIONS_REPETEES);
        assertThat(anomalie.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
    }

    @Test
    void doitPorterLesCodesDErreurDesAnomalies() {
        // Act
        AnomalieIntrouvable introuvable = new AnomalieIntrouvable();

        // Assert
        assertThat(introuvable.getMessage()).isEqualTo(AnomalieIntrouvable.CODE);
        assertThat(new ParametresAnomaliesHorsPortee().getMessage()).isEqualTo(ParametresAnomaliesHorsPortee.CODE);
    }

    private static TraitementAnomalie traitement(EtatAnomalie decision, Optional<String> motif) {
        return new TraitementAnomalie(UUID.randomUUID(), new TraitementAnomalie.Cible("cle", CAMP), decision, motif, PILOTE, LE);
    }

    @Test
    void doitRefuserParSonCodeUnExportDAnomaliesTropVaste() {
        // Act
        ExportAnomaliesTropVaste refus = new ExportAnomaliesTropVaste();

        // Assert
        assertThat(refus.code()).isEqualTo("pilotage.anomalies.export-trop-vaste");
        assertThat(refus).isInstanceOf(RegleMetierViolee.class);
    }

    private static List<BigDecimal> nombres(int... valeurs) {
        return Arrays.stream(valeurs).mapToObj(BigDecimal::valueOf).toList();
    }
}
