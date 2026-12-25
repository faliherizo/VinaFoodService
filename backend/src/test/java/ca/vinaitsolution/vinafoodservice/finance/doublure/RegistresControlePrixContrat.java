package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DecisionFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import org.junit.jupiter.api.Test;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.VERIFICATRICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ajustement;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des ports du contrôle des prix facturés, exécuté contre la doublure et contre PostgreSQL (LSP ; VF-21, EF-43). */
public interface RegistresControlePrixContrat {

    FactureRepository factures();

    DemandeAjustementRepository demandes();

    NumerosDemandeRepository numeros();

    ParametresControleRepository parametres();

    ControlePrixLecture lecture();

    private static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    private FactureFournisseur saisie(LocataireId locataire, String numero, ControlePrixFabrique.Destination destination) {
        FactureFournisseur facture = ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete(numero, JOUR, destination),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92.0000"),
                        ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1.5", "4.1250")));
        factures().ajouter(facture);
        return facture;
    }

    private DemandeAjustement preparee(LocataireId locataire, FactureFournisseur facture, int rang) {
        DemandeAjustement demande = ControlePrixFabrique.demande(locataire, facture, rang,
                List.of(ajustement(facture.lignes().getFirst().denree(), "12.00")));
        demandes().ajouter(demande);
        return demande;
    }

    @Test
    default void doitRelireUneFactureEtSesLignesDansSonSeulTenant() {
        // Arrange
        LocataireId locataire = locataire();

        // Act
        FactureFournisseur facture = saisie(locataire, "F-1001", ControlePrixFabrique.Destination.nouvelle());

        // Assert
        assertThat(factures().charger(locataire, facture.id())).get().satisfies(relue -> {
            assertThat(relue.entete()).isEqualTo(facture.entete());
            assertThat(relue.saisie().par()).isEqualTo(ACHETEUR);
            assertThat(relue.lignes()).extracting(LigneFacture::denree).containsExactlyElementsOf(facture.lignes().stream()
                    .map(LigneFacture::denree).toList());
            assertThat(relue.lignes().get(1).quantite()).isEqualByComparingTo("1.5");
            assertThat(relue.lignes().get(1).prix()).isEqualByComparingTo("4.125");
            assertThat(relue.montant()).isEqualByComparingTo(facture.montant());
        });
        assertThat(factures().charger(locataire(), facture.id())).isEmpty();
    }

    @Test
    default void doitRefuserUnNumeroDejaSaisiChezLeMemeFournisseur() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        saisie(locataire, "F-1002", destination);
        saisie(locataire, "F-1002", ControlePrixFabrique.Destination.nouvelle());

        // Act & Assert
        assertThatExceptionOfType(NumeroFactureDejaSaisi.class).isThrownBy(() -> saisie(locataire, "F-1002", destination));
    }

    @Test
    default void doitRetrouverUneFactureParSonFournisseurEtSonNumero() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        FactureFournisseur facture = saisie(locataire, "F-1003", destination);
        saisie(locataire, "F-1003", ControlePrixFabrique.Destination.nouvelle());

        // Act
        Optional<FactureId> trouvee = factures().numero(locataire, destination.fournisseur(), new NumeroFacture("F-1003"));

        // Assert
        assertThat(trouvee).contains(facture.id());
        assertThat(List.of(factures().numero(locataire(), destination.fournisseur(), new NumeroFacture("F-1003")),
                factures().numero(locataire, destination.fournisseur(), new NumeroFacture("F-9999")))).containsOnly(Optional.empty());
    }

    @Test
    default void doitLireLesFacturesDUneSemaineFiltreesEtBornees() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
        ControlePrixFabrique.Destination sud = ControlePrixFabrique.Destination.nouvelle();
        FactureFournisseur premiere = saisie(locataire, "F-2001", nord);
        FactureFournisseur seconde = saisie(locataire, "F-2002", nord);
        FactureFournisseur autreSite = saisie(locataire, "F-2003", sud);
        factures().ajouter(ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete("F-2004", JOUR.minusDays(1), nord),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "1"))));
        SemaineIso semaine = SemaineIso.de(JOUR);

        // Act
        List<FactureFournisseur> semaineEntiere = factures().deLaSemaine(locataire, new FiltreFactures(semaine, Optional.empty(),
                Optional.empty(), 10));

        // Assert
        assertThat(semaineEntiere).extracting(FactureFournisseur::id).containsExactlyInAnyOrder(premiere.id(), seconde.id(), autreSite.id());
        assertThat(factures().deLaSemaine(locataire, new FiltreFactures(semaine, Optional.of(nord.fournisseur()), Optional.empty(), 10)))
                .extracting(FactureFournisseur::id).containsExactly(premiere.id(), seconde.id());
        assertThat(factures().deLaSemaine(locataire, new FiltreFactures(semaine, Optional.empty(), Optional.of(Set.of(sud.site())), 10)))
                .extracting(FactureFournisseur::id).containsExactly(autreSite.id());
        assertThat(factures().deLaSemaine(locataire, new FiltreFactures(semaine, Optional.empty(), Optional.empty(), 2))).hasSize(2);
        assertThat(factures().deLaSemaine(locataire, new FiltreFactures(semaine, Optional.empty(), Optional.of(Set.of()), 10))).isEmpty();
        assertThat(factures().deLaSemaine(locataire(), new FiltreFactures(semaine, Optional.empty(), Optional.empty(), 10))).isEmpty();
    }

    @Test
    default void doitLireLesFacturesDUnePeriodeAuxSeulsSitesDemandesEtBornees() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
        ControlePrixFabrique.Destination sud = ControlePrixFabrique.Destination.nouvelle();
        FactureFournisseur premiere = saisie(locataire, "F-5001", nord);
        FactureFournisseur veille = ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete("F-5002", JOUR.minusDays(1), nord),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "1")));
        factures().ajouter(veille);
        factures().ajouter(ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete("F-5003", JOUR.minusDays(9), nord),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "1"))));
        saisie(locataire, "F-5004", sud);

        // Act
        List<FactureFournisseur> lues = factures().dansLaPeriode(locataire, new FiltrePeriodeFactures(JOUR.minusDays(1), JOUR,
                Set.of(nord.site()), 10));

        // Assert
        assertThat(lues).extracting(FactureFournisseur::id).containsExactly(veille.id(), premiere.id());
        assertThat(lues.getLast().lignes()).hasSize(2);
        assertThat(factures().dansLaPeriode(locataire, new FiltrePeriodeFactures(JOUR.minusDays(1), JOUR, Set.of(nord.site()), 1)))
                .extracting(FactureFournisseur::id).containsExactly(veille.id());
        assertThat(factures().dansLaPeriode(locataire, new FiltrePeriodeFactures(JOUR.minusDays(1), JOUR, Set.of(), 10))).isEmpty();
        assertThat(factures().dansLaPeriode(locataire(), new FiltrePeriodeFactures(JOUR.minusDays(1), JOUR, Set.of(nord.site()), 10)))
                .isEmpty();
    }

    @Test
    default void doitRelireUneDemandeSesLignesFigeesEtSonSuivi() {
        // Arrange
        LocataireId locataire = locataire();
        FactureFournisseur facture = saisie(locataire, "F-3001", ControlePrixFabrique.Destination.nouvelle());

        // Act
        DemandeAjustement demande = preparee(locataire, facture, 1);

        // Assert
        assertThat(demandes().charger(locataire, demande.id())).get().satisfies(relue -> {
            assertThat(relue.entete()).isEqualTo(demande.entete());
            assertThat(relue.etat()).isEqualTo(EtatAjustement.BROUILLON);
            assertThat(relue.contenu().motif()).isEqualTo(demande.contenu().motif());
            assertThat(relue.contenu().preparation().par()).isEqualTo(ACHETEUR);
            assertThat(relue.montant()).isEqualByComparingTo("12.00");
            assertThat(relue.contenu().lignes()).singleElement().satisfies(ligne -> {
                assertThat(ligne.facteurs().prix().source()).isEqualTo(SourcePrixConvenu.CONTRAT);
                assertThat(ligne.facteurs().prix().convenu()).isEqualByComparingTo("88");
                assertThat(ligne.facteurs().quantites().recue()).isEqualByComparingTo("3");
                assertThat(ligne.facteurs().ecartPrix()).isEqualByComparingTo("12");
            });
        });
        assertThat(demandes().charger(locataire(), demande.id())).isEmpty();
    }

    @Test
    default void doitEnregistrerChaqueTransitionSurLaVersionLue() {
        // Arrange
        LocataireId locataire = locataire();
        DemandeAjustement demande = preparee(locataire, saisie(locataire, "F-3002", ControlePrixFabrique.Destination.nouvelle()), 1);
        demande.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        demandes().enregistrer(demande, VersionAgregat.INITIALE);
        demande.consignerReponse(new DecisionFournisseur(false, Optional.empty(), Optional.of(new Justification("Prix révisé au contrat"))),
                CanalRepondant.PORTAIL_FOURNISSEUR, modification(1, ACHETEUR));

        // Act
        demandes().enregistrer(demande, new VersionAgregat(1));

        // Assert
        assertThat(demandes().charger(locataire, demande.id())).get().satisfies(relue -> {
            assertThat(relue.etat()).isEqualTo(EtatAjustement.REFUSEE);
            assertThat(relue.revision().version().numero()).isEqualTo(2);
            assertThat(relue.suivi().emission()).get().satisfies(acte -> assertThat(acte.par()).isEqualTo(VERIFICATRICE));
            assertThat(relue.suivi().reponse()).get().satisfies(reponse -> {
                assertThat(reponse.estAcceptee()).isFalse();
                assertThat(reponse.motifRefus()).contains(new Justification("Prix révisé au contrat"));
                assertThat(reponse.canal()).isEqualTo(CanalRepondant.PORTAIL_FOURNISSEUR);
            });
            assertThat(relue.suivi().reglement()).isEmpty();
        });
    }

    @Test
    default void doitRelireUneDemandeAccepteeEnPartiePuisReglee() {
        // Arrange
        LocataireId locataire = locataire();
        DemandeAjustement demande = preparee(locataire, saisie(locataire, "F-3004", ControlePrixFabrique.Destination.nouvelle()), 1);
        demande.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        demande.consignerReponse(new DecisionFournisseur(true, Optional.of(new BigDecimal("7.5")), Optional.empty()), CanalRepondant.CONSIGNEE,
                modification(1, ACHETEUR));
        demande.regler(modification(2, ACHETEUR));

        // Act
        demandes().enregistrer(demande, VersionAgregat.INITIALE);

        // Assert
        assertThat(demandes().charger(locataire, demande.id())).get().satisfies(relue -> {
            assertThat(relue.etat()).isEqualTo(EtatAjustement.REGLEE);
            assertThat(relue.suivi().reponse()).get().satisfies(reponse -> {
                assertThat(reponse.estAcceptee()).isTrue();
                assertThat(reponse.canal()).isEqualTo(CanalRepondant.CONSIGNEE);
                assertThat(reponse.montantAccepte()).hasValueSatisfying(montant -> assertThat(montant).isEqualByComparingTo("7.50"));
            });
            assertThat(relue.montantContrepasse()).isEqualByComparingTo("4.50");
            assertThat(relue.suivi().reglement()).isPresent();
        });
    }

    @Test
    default void doitRefuserUneTransitionEnregistreeSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = locataire();
        DemandeAjustement demande = preparee(locataire, saisie(locataire, "F-3003", ControlePrixFabrique.Destination.nouvelle()), 1);
        demande.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> demandes().enregistrer(demande, new VersionAgregat(4)));
    }

    @Test
    default void doitNeTenirPourDemandeesQueLesLignesDesDemandesNonRefusees() {
        // Arrange
        LocataireId locataire = locataire();
        FactureFournisseur facture = saisie(locataire, "F-4001", ControlePrixFabrique.Destination.nouvelle());
        DemandeAjustement refusee = preparee(locataire, facture, 1);
        refusee.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        refusee.consignerReponse(new DecisionFournisseur(false, Optional.empty(), Optional.of(new Justification("Non"))), CanalRepondant.CONSIGNEE,
                modification(1, ACHETEUR));
        demandes().enregistrer(refusee, VersionAgregat.INITIALE);
        DenreeId seconde = facture.lignes().get(1).denree();
        DemandeAjustement enCours = ControlePrixFabrique.demande(locataire, facture, 2, List.of(ajustement(seconde, "-3.00")));
        demandes().ajouter(enCours);

        // Act
        Set<DenreeId> demandees = demandes().denreesDemandees(locataire, facture.id());

        // Assert
        assertThat(demandees).containsExactly(seconde);
        assertThat(lecture().lignesDemandees(locataire, Set.of(facture.id()))).singleElement().isEqualTo(new LigneDemandeeVue(
                facture.id().valeur(), seconde.valeur(), enCours.id().valeur(), "CH-2026-0002", NatureAjustement.CHARGE,
                EtatAjustement.BROUILLON));
        assertThat(lecture().lignesDemandees(locataire, Set.of())).isEmpty();
        assertThat(demandes().denreesDemandees(locataire(), facture.id())).isEmpty();
    }

    @Test
    default void doitRefuserUneLigneDejaPorteeParUneDemandeEnCoursDeLaMemeFacture() {
        // Arrange
        LocataireId locataire = locataire();
        FactureFournisseur facture = saisie(locataire, "F-4101", ControlePrixFabrique.Destination.nouvelle());
        DemandeAjustement premiere = preparee(locataire, facture, 1);
        DemandeAjustement seconde = ControlePrixFabrique.demande(locataire, facture, 2,
                List.of(ajustement(facture.lignes().getFirst().denree(), "12.00")));

        // Act
        Throwable refus = catchThrowable(() -> demandes().ajouter(seconde));

        // Assert
        assertThat(refus).isInstanceOf(LigneDejaDemandee.class);
        assertThat(demandes().charger(locataire, seconde.id())).isEmpty();
        assertThat(demandes().charger(locataire, premiere.id())).isPresent();
    }

    @Test
    default void doitLibererLesLignesDUneDemandeRefusee() {
        // Arrange
        LocataireId locataire = locataire();
        FactureFournisseur facture = saisie(locataire, "F-4102", ControlePrixFabrique.Destination.nouvelle());
        DemandeAjustement refusee = preparee(locataire, facture, 1);
        refusee.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        refusee.consignerReponse(new DecisionFournisseur(false, Optional.empty(), Optional.of(new Justification("Non"))), CanalRepondant.CONSIGNEE,
                modification(1, ACHETEUR));
        demandes().enregistrer(refusee, VersionAgregat.INITIALE);
        DemandeAjustement nouvelle = ControlePrixFabrique.demande(locataire, facture, 2,
                List.of(ajustement(facture.lignes().getFirst().denree(), "12.00")));

        // Act
        demandes().ajouter(nouvelle);

        // Assert
        assertThat(demandes().charger(locataire, nouvelle.id())).isPresent();
        assertThat(demandes().denreesDemandees(locataire, facture.id())).containsExactly(facture.lignes().getFirst().denree());
    }

    @Test
    default void doitNumeroterParTenantNatureEtAnnee() {
        // Arrange
        LocataireId locataire = locataire();
        numeros().prochain(locataire, NatureAjustement.CREDIT, 2026);

        // Act
        int second = numeros().prochain(locataire, NatureAjustement.CREDIT, 2026);

        // Assert
        assertThat(second).isEqualTo(2);
        assertThat(numeros().prochain(locataire, NatureAjustement.CHARGE, 2026)).isEqualTo(1);
        assertThat(numeros().prochain(locataire, NatureAjustement.CREDIT, 2027)).isEqualTo(1);
        assertThat(numeros().prochain(locataire(), NatureAjustement.CREDIT, 2026)).isEqualTo(1);
    }

    @Test
    default void doitEnregistrerLesParametresPuisLesRemplacerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresControle parametres = ParametresControle.parDefaut(locataire);
        parametres.remplacer(new ParametresControle.Reglages(new ToleranceEcart(q("1"), q("5")), SeuilDoubleControle.AUCUN, ReponseDemandes.LES_DEUX),
                modification(0, ACHETEUR));
        parametres().enregistrer(parametres, VersionAgregat.INITIALE);
        parametres.remplacer(new ParametresControle.Reglages(new ToleranceEcart(q("2.5"), q("0")), new SeuilDoubleControle(Optional.of(q("1000"))),
                ReponseDemandes.FOURNISSEUR), modification(1, ACHETEUR));

        // Act
        parametres().enregistrer(parametres, new VersionAgregat(1));

        // Assert
        assertThat(lecture().parametres(locataire)).get().satisfies(vue -> {
            assertThat(vue.tolerancePourcentage()).isEqualByComparingTo("2.5");
            assertThat(vue.toleranceMontant()).isEqualByComparingTo("0");
            assertThat(vue.seuilDoubleControle()).get().satisfies(seuil -> assertThat(seuil).isEqualByComparingTo("1000"));
            assertThat(vue.reponseDemandes()).isEqualTo("FOURNISSEUR");
            assertThat(vue.version()).isEqualTo(2);
        });
        assertThat(parametres().charger(locataire)).get().satisfies(relus -> {
            assertThat(relus.revision().auteur()).contains(ACHETEUR);
            assertThat(relus.reponseDemandes()).isEqualTo(ReponseDemandes.FOURNISSEUR);
        });
        assertThat(lecture().parametres(locataire())).isEmpty();
    }

    @Test
    default void doitRefuserDeRemplacerDesParametresSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = locataire();
        ParametresControle parametres = ParametresControle.parDefaut(locataire);
        parametres.remplacer(new ParametresControle.Reglages(new ToleranceEcart(q("1"), q("5")), SeuilDoubleControle.AUCUN, ReponseDemandes.LES_DEUX),
                modification(0, ACHETEUR));
        parametres().enregistrer(parametres, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(parametres, VersionAgregat.INITIALE));
    }

    @Test
    default void doitListerLesDemandesFiltreesRecentesDAbord() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
        FactureFournisseur facture = saisie(locataire, "F-5001", nord);
        DemandeAjustement brouillon = preparee(locataire, facture, 1);
        FactureFournisseur autre = saisie(locataire, "F-5002", ControlePrixFabrique.Destination.nouvelle());
        DemandeAjustement emise = preparee(locataire, autre, 2);
        emise.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        demandes().enregistrer(emise, VersionAgregat.INITIALE);
        CriteresDemandes toutes = new CriteresDemandes(Optional.empty(), Optional.empty(), Optional.empty(), false);

        // Act
        Page<DemandeVue> page = lecture().demandes(locataire, toutes, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> assertThat(vue.numero()).isEqualTo("CR-2026-0001"));
        assertThat(lecture().demandes(locataire, new CriteresDemandes(Optional.empty(), Optional.empty(), Optional.empty(), true),
                new Pagination(1, 20)).elements()).extracting(DemandeVue::id).containsExactly(emise.id().valeur());
        assertThat(lecture().demandes(locataire, new CriteresDemandes(Optional.of(EtatAjustement.BROUILLON), Optional.of(nord.fournisseur()),
                Optional.of(Set.of(nord.site())), false), new Pagination(1, 20)).elements()).singleElement().satisfies(vue -> {
                    assertThat(vue.id()).isEqualTo(brouillon.id().valeur());
                    assertThat(vue.facture().numero()).isEqualTo("F-5001");
                    assertThat(vue.destinataire().fournisseurNom()).isEqualTo(facture.entete().fournisseurNom());
                    assertThat(vue.montant().valeur()).isEqualByComparingTo("12.00");
                    assertThat(vue.montant().devise()).isEqualTo("CAD");
                    assertThat(vue.preparation().par()).isEqualTo(ACHETEUR.sujet());
                });
        assertThat(lecture().demandes(locataire(), toutes, new Pagination(1, 20)).total()).isZero();
        assertThat(lecture().demandes(locataire, new CriteresDemandes(Optional.empty(), Optional.empty(), Optional.of(Set.of()), false),
                new Pagination(1, 20)).total()).isZero();
    }

    @Test
    default void doitDetaillerUneDemandeDansSonSeulTenant() {
        // Arrange
        LocataireId locataire = locataire();
        FactureFournisseur facture = saisie(locataire, "F-6001", ControlePrixFabrique.Destination.nouvelle());
        DemandeAjustement demande = preparee(locataire, facture, 1);
        demande.emettre(modification(0, VERIFICATRICE), SeuilDoubleControle.AUCUN);
        demande.consignerReponse(new DecisionFournisseur(true, Optional.empty(), Optional.empty()), CanalRepondant.CONSIGNEE,
                modification(1, ACHETEUR));
        demandes().enregistrer(demande, VersionAgregat.INITIALE);

        // Act
        var detail = lecture().demande(locataire, demande.id());

        // Assert
        assertThat(detail).get().satisfies(vue -> {
            assertThat(vue.demande().facture().numero()).isEqualTo("F-6001");
            assertThat(vue.motif()).isEqualTo("Prix facturé au-dessus du prix convenu");
            assertThat(vue.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.montant()).isEqualByComparingTo("12.00"));
            assertThat(vue.actes().emission()).isPresent();
            assertThat(vue.actes().reponse()).get().satisfies(reponse -> {
                assertThat(reponse.estAcceptee()).isTrue();
                assertThat(reponse.montantAccepte()).isEmpty();
            });
            assertThat(vue.actes().reglement()).isEmpty();
            assertThat(vue.demande().version()).isEqualTo(2);
        });
        assertThat(lecture().demande(locataire(), demande.id())).isEmpty();
    }

    @Test
    default void doitListerLesFournisseursFacturesParNom() {
        // Arrange
        LocataireId locataire = locataire();
        ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
        saisie(locataire, "F-7001", nord);
        saisie(locataire, "F-7002", nord);

        // Act
        List<FournisseurFactureVue> fournisseurs = lecture().fournisseurs(locataire);

        // Assert
        assertThat(fournisseurs).containsExactly(new FournisseurFactureVue(nord.fournisseur().valeur(), "Distribution Nord (fictive)"));
        assertThat(lecture().fournisseurs(locataire())).isEmpty();
    }
}
