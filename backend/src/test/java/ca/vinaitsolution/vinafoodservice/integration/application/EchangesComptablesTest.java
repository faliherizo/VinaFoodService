package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ImportComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteComptableNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Importation et expédition comptables (VF-27) : chaque ligne lue est traduite par les correspondances puis confiée à la finance ;
 * déjà présente, elle est comptée ; refusée, elle part en quarantaine avec son motif ; la boîte d'envoi traduit le site et le
 * fournisseur en codes externes, accuse, retente ou diffère quand le disjoncteur est ouvert.
 */
class EchangesComptablesTest {

    private final ComptabiliteEssai essai = new ComptabiliteEssai();

    private ConnecteurComptable connecteur() {
        return essai.regler(ComptabiliteFabrique.TOUTES, true);
    }

    @Test
    void doitImporterCompterEtMettreEnQuarantaineLesBudgets() {
        // Arrange
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        essai.strategie.programmer(List.of(new BudgetExterneVue("BUD-1", "CC100", 2026, List.of(BigDecimal.TEN), "CAD"),
                new BudgetExterneVue("BUD-2", "CC100", 2027, List.of(BigDecimal.ONE), "CAD"),
                new BudgetExterneVue("BUD-3", "CC999", 2026, List.of(), "CAD")), List.of(), List.of());
        essai.cible.connaitre("BUD-2");

        // Act
        ChargementComptable chargement = essai.importation().charger(connecteur(), TypeChargement.BUDGETS, Declenchement.PLANIFIE);

        // Assert
        assertThat(chargement.bilan()).isEqualTo(new BilanChargement(3, 1, 1, List.of(new LigneRejetee(3, Optional.of("BUD-3"),
                CorrespondanceAbsente.CENTRE_COUTS))));
        assertThat(essai.cible.recus().getFirst()).isEqualTo(new BudgetImporteVue("BUD-1", essai.site, 2026, List.of(BigDecimal.TEN),
                "CAD"));
        assertThat(essai.memoire.chargements(essai.locataire, ComptabiliteEssai.PREMIERE).total()).isEqualTo(1);
    }

    @Test
    void doitTraduireLesFacturesEtTolererUnePieceAbsente() {
        // Arrange
        UUID denree = UUID.randomUUID();
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", essai.fournisseur);
        essai.correspondre(TypeCorrespondance.ARTICLE, "MAT-1", denree);
        essai.strategie.programmer(List.of(), List.of(new FactureExterneVue("FAC-1", "F100", new FactureExterneVue.PieceFactureExterne(
                "F-42", LocalDate.parse("2026-11-30"), "C-1", "CAD"), List.of(new FactureExterneVue.ArticleFactureExterne("MAT-1",
                BigDecimal.TWO, BigDecimal.TEN))), new FactureExterneVue("FAC-2", "F100", null, List.of())), List.of());

        // Act
        essai.importation().charger(connecteur(), TypeChargement.FACTURES, Declenchement.MANUEL);

        // Assert
        assertThat(essai.cible.recus()).containsExactly(new FactureImporteeVue(essai.fournisseur,
                new FactureImporteeVue.PieceFactureImportee("F-42", LocalDate.parse("2026-11-30"), "C-1", "CAD"),
                List.of(new FactureImporteeVue.ArticleFactureImporte(denree, BigDecimal.TWO, BigDecimal.TEN))),
                new FactureImporteeVue(essai.fournisseur, new FactureImporteeVue.PieceFactureImportee(null, null, null, null), List.of()));
    }

    @Test
    void doitTirerLeFaitDUnPaiementDeSaReferenceEtExigerCelleCi() {
        // Arrange
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", essai.fournisseur);
        essai.strategie.programmer(List.of(), List.of(), List.of(new PaiementExterneVue("PAI-1", "F100", "F-42",
                LocalDate.parse("2026-12-01"), BigDecimal.ONE), new PaiementExterneVue(" ", "F100", "F-42", null, null),
                new PaiementExterneVue(null, "F100", "F-42", null, null)));

        // Act
        ChargementComptable chargement = essai.importation().charger(connecteur(), TypeChargement.PAIEMENTS, Declenchement.MANUEL);

        // Assert
        assertThat(essai.cible.recus()).containsExactly(new PaiementImporteVue(UUID.nameUUIDFromBytes("paiement-comptable:PAI-1"
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)), "PAI-1", essai.fournisseur, "F-42", LocalDate.parse("2026-12-01"),
                BigDecimal.ONE));
        assertThat(chargement.bilan().rejetees()).extracting(LigneRejetee::motif).containsExactly(ImportComptable.REFERENCE_REQUISE,
                ImportComptable.REFERENCE_REQUISE);
    }

    @Test
    void doitPrendreLeMotifDUnRefusDeLaFinance() {
        // Arrange
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        essai.strategie.programmer(List.of(new BudgetExterneVue("BUD-1", "CC100", 2026, List.of(), "CAD"),
                new BudgetExterneVue("BUD-3", "CC100", 2026, List.of(), "CAD")), List.of(), List.of());
        essai.cible.refuser("BUD-1", ValidationEchouee.surLeChamp("montants", "finance.budget.montants-invalides"));
        essai.cible.refuser("BUD-3", new RegleMetierViolee("finance.budget.site-hors-portee"));

        // Act
        ChargementComptable chargement = essai.importation().charger(connecteur(), TypeChargement.BUDGETS, Declenchement.MANUEL);

        // Assert
        assertThat(chargement.bilan().rejetees()).extracting(LigneRejetee::motif).containsExactly("finance.budget.montants-invalides",
                "finance.budget.site-hors-portee");
    }

    @Test
    void doitConsignerUnChargementEchoueSansRienImporter() {
        // Arrange
        essai.strategie.echouer(EchangeEchoue.REFUS_COMPTABLE);

        // Act
        ChargementComptable chargement = essai.importation().charger(connecteur(), TypeChargement.FACTURES, Declenchement.PLANIFIE);

        // Assert
        assertThat(List.of(chargement.echec(), essai.memoire.fraicheur(essai.locataire).dernierEchec()))
                .containsExactly(Optional.of(EchangeEchoue.REFUS_COMPTABLE), Optional.of(EchangesFabrique.LE));
    }

    @Test
    void doitNeDemanderQueCeQuiAChangeDepuisLeDernierSucces() {
        // Arrange
        ConnecteurComptable connecteur = connecteur();
        essai.importation().charger(connecteur, TypeChargement.BUDGETS, Declenchement.MANUEL);
        essai.horloge.avancer(java.time.Duration.ofHours(1));

        // Act
        essai.importation().charger(connecteur, TypeChargement.BUDGETS, Declenchement.MANUEL);

        // Assert
        assertThat(essai.strategie.depuis()).containsExactly(Optional.empty(), Optional.of(EchangesFabrique.LE));
    }

    @Test
    void doitNeJamaisFinirUnChargementAvantSonDebut() {
        // Arrange
        Iterator<Instant> instants = List.of(EchangesFabrique.LE, EchangesFabrique.LE.minusSeconds(30)).iterator();
        Horloge reculante = new Horloge() {
            @Override
            public Instant maintenant() {
                return instants.next();
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-12-01");
            }
        };
        ImportComptable importation = new ImportComptable(new ImportComptable.Sources(essai.passerelles, essai.memoire), essai.cible,
                new ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviComptable(essai.memoire, essai.horloge,
                        PolitiqueResilience.PAR_DEFAUT), new ImportComptable.Journal(essai.memoire, essai.identifiants(), reculante));

        // Act
        ChargementComptable chargement = importation.charger(connecteur(), TypeChargement.BUDGETS, Declenchement.MANUEL);

        // Assert
        assertThat(chargement.deroulement().fin()).isEqualTo(EchangesFabrique.LE);
    }

    @Test
    void doitNeRienAppelerQuandLeDisjoncteurEstOuvert() {
        // Arrange
        ConnecteurComptable connecteur = connecteur();
        essai.memoire.noterSante(essai.locataire, new SanteConnecteur(Optional.empty(), Optional.empty(), 5,
                Optional.of(EchangesFabrique.LE.plusSeconds(600)), Optional.empty()));

        // Act
        ChargementComptable chargement = essai.importation().charger(connecteur, TypeChargement.BUDGETS, Declenchement.PLANIFIE);

        // Assert
        assertThat(List.of(chargement.echec(), essai.strategie.appels())).containsExactly(Optional.of(EchangeEchoue.DISJONCTEUR), 0);
    }

    @Test
    void doitExpedierUneEcritureTraduiteEtLAccuser() {
        // Arrange
        connecteur();
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", envoi.objet().contenu().site());
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", envoi.objet().contenu().fournisseur());
        essai.memoire.programmer(envoi);

        // Act
        essai.expedition().expedier(envoi);

        // Assert
        assertThat(essai.strategie.ecritures()).containsExactly(new EcritureSortanteVue("ENGAGEMENT", envoi.cleIdempotence(),
                "C-2026-0042", new EcritureSortanteVue.ImputationSortante("CC100", "F100", LocalDate.parse("2026-12-01")),
                new EcritureSortanteVue.SommeSortante(new BigDecimal("1250.40"), "CAD")));
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi().etat()).isEqualTo(EtatEnvoi.ENVOYE);
    }

    @Test
    void doitRetenterUnEnvoiSansCorrespondanceAvecLeMotif() {
        // Arrange
        connecteur();
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.DEMANDE_CREDIT, UUID.randomUUID());
        essai.memoire.programmer(envoi);

        // Act
        essai.expedition().expedier(envoi);

        // Assert
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi().dernierCode())
                .contains(CorrespondanceAbsente.CENTRE_COUTS);
    }

    @Test
    void doitRetenterUnEnvoiRefuseParLeSystemeComptable() {
        // Arrange
        connecteur();
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", envoi.objet().contenu().site());
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", envoi.objet().contenu().fournisseur());
        essai.memoire.programmer(envoi);
        essai.strategie.echouer(EchangeEchoue.REFUS_COMPTABLE);

        // Act
        essai.expedition().expedier(envoi);

        // Assert
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi()).satisfies(suivi -> assertThat(List.of(
                suivi.essais(), suivi.dernierCode())).containsExactly(1, Optional.of(EchangeEchoue.REFUS_COMPTABLE)));
    }

    @Test
    void doitDiffererUnEnvoiQuandLeDisjoncteurEstOuvertSansCompterDEssai() {
        // Arrange
        connecteur();
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", envoi.objet().contenu().site());
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", envoi.objet().contenu().fournisseur());
        essai.memoire.programmer(envoi);
        essai.memoire.noterSante(essai.locataire, new SanteConnecteur(Optional.empty(), Optional.empty(), 5,
                Optional.of(EchangesFabrique.LE.plusSeconds(600)), Optional.empty()));

        // Act
        essai.expedition().expedier(envoi);

        // Assert
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi()).satisfies(suivi -> assertThat(List.of(
                suivi.essais(), suivi.prochainEssai())).containsExactly(0, Optional.of(EchangesFabrique.LE.plus(
                PolitiqueResilience.PAR_DEFAUT.pauseDisjoncteur()))));
    }

    @Test
    void doitRetenterUnEnvoiQueLeConnecteurNAssurePlus() {
        // Arrange
        essai.regler(Set.of(CapaciteComptable.BUDGETS), true);
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.memoire.programmer(envoi);

        // Act
        essai.expedition().expedier(envoi);

        // Assert
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi().dernierCode())
                .contains(CapaciteComptableNonOfferte.CODE);
    }

    @Test
    void doitTenirDesMontantsOuArticlesAbsentsPourDesListesVides() {
        // Act
        List<List<?>> listes = List.of(new BudgetExterneVue("BUD-1", "CC100", 2026, null, "CAD").montants(),
                new FactureExterneVue("FAC-1", "F100", null, null).articles());

        // Assert
        assertThat(listes).containsOnly(List.of());
    }

    @Test
    void doitOffrirLesCodesDeProtocoleTries() {
        // Act
        List<String> codes = essai.passerelles.codes();

        // Assert
        assertThat(codes).containsExactly("demonstration", ComptabiliteEssai.PROTOCOLE);
    }

    @Test
    void doitRefuserUnProtocoleNonOffert() {
        // Arrange
        PasserellesComptables passerelles = essai.passerelles;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> passerelles.exiger(new CodeProtocole("inconnu")))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("protocole"));
    }
}
