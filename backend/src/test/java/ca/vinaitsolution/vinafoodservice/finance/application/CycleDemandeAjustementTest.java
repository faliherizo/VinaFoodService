package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.FaireAvancerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.FaireAvancerDemandeCommande.Transition;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.PreparerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresControleCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.FaireAvancerDemandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CanalRepondantRefuse;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.EmissionParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.VERIFICATRICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Préparation, émission, réponse et règlement d'une demande de crédit ou de charge (VF-21, EF-43 ; ADR 0148). */
class CycleDemandeAjustementTest {

    private static final String MOTIF = "Prix facturé au-dessus du prix convenu";
    private static final Acteur FOURNISSEUR = new Acteur("fournisseur-portail");

    private final BancControlePrix banc = new BancControlePrix();
    private final ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
    private final CommandeFactureeVue commande = banc.sources.commande("C-2026-0004", destination, Optional.of(JOUR), "3");
    private final UUID poulet = commande.articles().getFirst().denreeId();
    private final FactureFournisseur facture = facture("92");

    CycleDemandeAjustementTest() {
        banc.sources.convenir(commande, "88", SourcePrixConvenu.CONTRAT, Optional.of(q("2")));
    }

    private FactureFournisseur facture(String prix) {
        FactureFournisseur.Entete gabarit = ControlePrixFabrique.entete("F-" + prix, JOUR, destination);
        FactureFournisseur saisie = ControlePrixFabrique.facture(banc.locataire, new FactureFournisseur.Entete(gabarit.emission(),
                gabarit.fournisseur(), gabarit.fournisseurNom(), gabarit.site(), new CommandeRattachee(commande.id(), commande.numero()),
                gabarit.devise()), List.of(ControlePrixFabrique.ligne(new DenreeId(
                poulet), "3", prix)));
        banc.registres.ajouter(saisie);
        return saisie;
    }

    private PreparerDemandeCommande preparation(FactureFournisseur origine, List<UUID> denrees) {
        return new PreparerDemandeCommande(banc.locataire, Optional.of(origine.id().valeur()), denrees, Optional.of(MOTIF), ACHETEUR);
    }

    private DemandePrepareeVue preparee() {
        return banc.preparer().traiter(preparation(facture, List.of(poulet)));
    }

    private FaireAvancerDemandeCommande transition(DemandePrepareeVue demande, FaireAvancerDemandeCommande.Transition transition, long version,
                                                   Acteur auteur) {
        return new FaireAvancerDemandeCommande(banc.locataire, new DemandeId(demande.id()), transition, new VersionAgregat(version), auteur);
    }

    @Test
    void doitPreparerUnCreditNumeroteAPartirDUneLigneEnEcart() {
        // Act
        DemandePrepareeVue demande = preparee();

        // Assert
        assertThat(demande.numero()).isEqualTo("CR-2026-0001");
        assertThat(demande.nature()).isEqualTo(NatureAjustement.CREDIT);
        assertThat(demande.montant()).isEqualByComparingTo("12.00");
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get().satisfies(enregistree -> {
            assertThat(enregistree.etat()).isEqualTo(EtatAjustement.BROUILLON);
            assertThat(enregistree.contenu().motif()).isEqualTo(new Justification(MOTIF));
            assertThat(enregistree.contenu().lignes()).singleElement().satisfies(ligne -> {
                assertThat(ligne.facteurs().prix().source()).isEqualTo(SourcePrixConvenu.CONTRAT);
                assertThat(ligne.facteurs().ecartPrix()).isEqualByComparingTo("12.00");
            });
        });
    }

    @Test
    void doitPreparerUneChargeAvecLesTolerancesEnregistreesDuTenant() {
        // Arrange
        banc.remplacerParametres().traiter(new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.of(q("0")), Optional.of(q("1")), Optional.empty(), Optional.empty()), ACHETEUR));
        FactureFournisseur sousFacturee = facture("80");

        // Act
        DemandePrepareeVue demande = banc.preparer().traiter(preparation(sousFacturee, List.of(poulet)));

        // Assert
        assertThat(demande.numero()).isEqualTo("CH-2026-0001");
        assertThat(demande.montant()).isEqualByComparingTo("24.00");
    }

    @Test
    void doitRefuserUneLigneQuiNEstPasEnEcart() {
        // Arrange
        FactureFournisseur conforme = facture("88");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.preparer().traiter(preparation(conforme, List.of(poulet))))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("denreeIds", DemandeAjustement.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUneLigneHorsFactureOuRepetee() {
        // Arrange
        PreparerDemandeCommande repetee = preparation(facture, List.of(poulet, poulet));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.preparer().traiter(repetee))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("denreeIds", DemandeAjustement.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUnePreparationSansLigne() {
        // Arrange
        PreparerDemandeCommande vide = preparation(facture, List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.preparer().traiter(vide));
    }

    @Test
    void doitRefuserUneLigneDejaPorteeParUneDemandeEnCours() {
        // Arrange
        preparee();

        // Act & Assert
        assertThatExceptionOfType(LigneDejaDemandee.class).isThrownBy(this::preparee);
    }

    @Test
    void doitTenirPourIntrouvableUneFactureAbsenteOuHorsPortee() {
        // Arrange
        banc.restreindre(PermissionControlePrix.SAISIR, UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(FactureIntrouvable.class).isThrownBy(this::preparee);
    }

    @Test
    void doitTenirPourIntrouvableUneDemandeSansFacture() {
        // Arrange
        PreparerDemandeCommande sansFacture = new PreparerDemandeCommande(banc.locataire, Optional.empty(), List.of(poulet),
                Optional.of(MOTIF), ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(FactureIntrouvable.class).isThrownBy(() -> banc.preparer().traiter(sansFacture));
    }

    @Test
    void doitEmettreUneDemandeEtPublierSonEvenement() {
        // Arrange
        DemandePrepareeVue demande = preparee();

        // Act
        VersionEnregistreeVue version = banc.avancer().traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0,
                VERIFICATRICE));

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.evenements).singleElement().isInstanceOfSatisfying(DemandeCreditEmise.class,
                emise -> assertThat(emise.numero()).isEqualTo("CR-2026-0001"));
    }

    @Test
    void doitExigerUneAutrePersonneAuDelaDuSeuilEnregistre() {
        // Arrange
        banc.remplacerParametres().traiter(new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.of(q("0")), Optional.of(q("0")), Optional.of(q("10")), Optional.empty()), ACHETEUR));
        FaireAvancerDemandeCommande parLAuteur = transition(preparee(), FaireAvancerDemandeCommande.Transition.emission(), 0, ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(EmissionParLAuteur.class).isThrownBy(() -> banc.avancer().traiter(parLAuteur));
    }

    @Test
    void doitConsignerLeRefusMotivePuisLibererLaLigne() {
        // Arrange
        DemandePrepareeVue demande = preparee();
        FaireAvancerDemandeGestionnaire avancer = banc.avancer();
        avancer.traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        avancer.traiter(transition(demande, Transition.reponse(Optional.of(false), Optional.of("Prix révisé"), Optional.empty()), 1,
                ACHETEUR));

        // Act
        DemandePrepareeVue nouvelle = preparee();

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get()
                .satisfies(refusee -> assertThat(refusee.etat()).isEqualTo(EtatAjustement.REFUSEE));
        assertThat(nouvelle.numero()).isEqualTo("CR-2026-0002");
    }

    @Test
    void doitReglerUneDemandeAccepteeEtIgnorerUnMotifVide() {
        // Arrange
        DemandePrepareeVue demande = preparee();
        FaireAvancerDemandeGestionnaire avancer = banc.avancer();
        avancer.traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        avancer.traiter(transition(demande, Transition.reponse(Optional.of(true), Optional.of("  "), Optional.empty()), 1,
                ACHETEUR));

        // Act
        VersionEnregistreeVue version = avancer.traiter(transition(demande, FaireAvancerDemandeCommande.Transition.reglement(), 2, ACHETEUR));

        // Assert
        assertThat(version.version()).isEqualTo(3);
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get()
                .satisfies(reglee -> assertThat(reglee.etat()).isEqualTo(EtatAjustement.REGLEE));
    }

    @Test
    void doitConsignerUneAcceptationPartielleEtPublierLEcartAContrepasser() {
        // Arrange
        DemandePrepareeVue demande = preparee();
        banc.avancer().traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        FaireAvancerDemandeCommande partielle = transition(demande, Transition.reponse(Optional.of(true),
                Optional.empty(), Optional.of(new BigDecimal("8.00"))), 1, ACHETEUR);

        // Act
        banc.avancer().traiter(partielle);

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get().satisfies(acceptee -> {
            assertThat(acceptee.etat()).isEqualTo(EtatAjustement.ACCEPTEE);
            assertThat(acceptee.montantContrepasse()).isEqualByComparingTo("4.00");
        });
        assertThat(banc.evenements).last().isInstanceOfSatisfying(ReponseFournisseurDonnee.class, reponse ->
                assertThat(reponse.ecart().montant()).isEqualByComparingTo("4.00"));
    }

    @Test
    void doitExigerLaReponseDuFournisseur() {
        // Arrange
        DemandePrepareeVue demande = preparee();
        banc.avancer().traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        FaireAvancerDemandeCommande sansReponse = transition(demande, Transition.reponse(Optional.empty(),
                Optional.empty(), Optional.empty()), 1, ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.avancer().traiter(sansReponse))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("acceptee", FaireAvancerDemandeGestionnaire.REPONSE_INVALIDE));
    }

    @Test
    void doitRefuserUneTransitionSurUneVersionDepassee() {
        // Arrange
        FaireAvancerDemandeCommande perimee = transition(preparee(), FaireAvancerDemandeCommande.Transition.emission(), 5, VERIFICATRICE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> banc.avancer().traiter(perimee));
    }

    @Test
    void doitCacherUnBrouillonAuFournisseurRattache() {
        // Arrange
        FaireAvancerDemandeCommande emission = transition(preparee(), FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE);
        banc.rattacher(destination.fournisseur());

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.avancer().traiter(emission));
    }

    @Test
    void doitTenirPourIntrouvableUneDemandeHorsDeLaPorteeDEmission() {
        // Arrange
        FaireAvancerDemandeCommande emission = transition(preparee(), FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE);
        banc.rattacher(new FournisseurId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.avancer().traiter(emission));
    }

    @Test
    void doitLaisserLeFournisseurRattacheConsignerSaReponseAUneDemandeEmise() {
        // Arrange
        DemandePrepareeVue demande = preparee();
        banc.avancer().traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        banc.rattacher(destination.fournisseur());

        // Act
        VersionEnregistreeVue version = banc.avancer().traiter(transition(demande, Transition.reponse(
                Optional.of(true), Optional.empty(), Optional.empty()), 1, ACHETEUR));

        // Assert
        assertThat(version.version()).isEqualTo(2);
    }
    private DemandePrepareeVue emiseAuFournisseur() {
        DemandePrepareeVue demande = preparee();
        banc.avancer().traiter(transition(demande, FaireAvancerDemandeCommande.Transition.emission(), 0, VERIFICATRICE));
        banc.evenements.clear();
        return demande;
    }

    private void reglerReponseDemandes(String valeur) {
        banc.remplacerParametres().traiter(new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.of(q("0")), Optional.of(q("0")), Optional.empty(), Optional.of(valeur)),
                ACHETEUR));
    }

    private FaireAvancerDemandeCommande refus(DemandePrepareeVue demande, long version) {
        return transition(demande, Transition.reponse(Optional.of(false), Optional.of("Prix déjà crédité"), Optional.empty()),
                version, FOURNISSEUR);
    }

    @Test
    void doitEnregistrerLaReponseDuFournisseurParLePortailEtPublierSonEvenement() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        banc.rattacher(destination.fournisseur());

        // Act
        banc.avancer().traiter(refus(demande, 1));

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get().satisfies(refusee -> {
            assertThat(refusee.etat()).isEqualTo(EtatAjustement.REFUSEE);
            assertThat(refusee.suivi().reponse()).get().satisfies(reponse -> {
                assertThat(reponse.canal()).isEqualTo(CanalRepondant.PORTAIL_FOURNISSEUR);
                assertThat(reponse.acte().par()).isEqualTo(FOURNISSEUR);
            });
        });
        assertThat(banc.evenements).singleElement().isInstanceOfSatisfying(ReponseFournisseurDonnee.class,
                donnee -> assertThat(donnee.estParLePortail()).isTrue());
    }

    @Test
    void doitConsignerLaReponseSaisieParLAcheteur() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        banc.restreindre(PermissionControlePrix.REPONDRE);

        // Act
        banc.avancer().traiter(transition(demande, Transition.reponse(Optional.of(true), Optional.empty(), Optional.empty()), 1,
                ACHETEUR));

        // Assert
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get()
                .satisfies(acceptee -> assertThat(acceptee.suivi().reponse()).get().extracting(ReponseFournisseur::canal)
                        .isEqualTo(CanalRepondant.CONSIGNEE));
        assertThat(banc.evenements).singleElement().isInstanceOfSatisfying(ReponseFournisseurDonnee.class,
                donnee -> assertThat(donnee.estParLePortail()).isFalse());
    }

    @Test
    void doitRefuserLaReponseDuFournisseurQuandLeTenantNeLAdmetPas() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        reglerReponseDemandes("ACHETEUR");
        banc.rattacher(destination.fournisseur());

        // Act
        Throwable refuse = catchThrowable(() -> banc.avancer().traiter(refus(demande, 1)));

        // Assert
        assertThat(refuse).isInstanceOf(CanalRepondantRefuse.class);
        assertThat(banc.registres.charger(banc.locataire, new DemandeId(demande.id()))).get()
                .satisfies(intacte -> assertThat(intacte.etat()).isEqualTo(EtatAjustement.EMISE));
        assertThat(banc.evenements).isEmpty();
    }

    @Test
    void doitRefuserLaConsignationQuandSeulLeFournisseurRepond() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        reglerReponseDemandes("FOURNISSEUR");
        FaireAvancerDemandeCommande consignation = transition(demande, Transition.reponse(Optional.of(true),
                Optional.empty(), Optional.empty()), 1, ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(CanalRepondantRefuse.class).isThrownBy(() -> banc.avancer().traiter(consignation));
    }

    @Test
    void doitTenirPourIntrouvableLaDemandeDUnAutreFournisseur() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        banc.rattacher(new FournisseurId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.avancer().traiter(refus(demande, 1)));
    }

    @Test
    void doitRefuserAuFournisseurSansPermissionDeRepondre() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        banc.rattacher(destination.fournisseur());
        banc.restreindre(PermissionControlePrix.REPONDRE);
        banc.restreindre(PermissionControlePrix.SAISIR);

        // Act & Assert
        assertThatExceptionOfType(ControleHorsPortee.class).isThrownBy(() -> banc.avancer().traiter(refus(demande, 1)));
    }

    @Test
    void doitRefuserLaSecondeReponseSurLaVersionDejaDepassee() {
        // Arrange
        DemandePrepareeVue demande = emiseAuFournisseur();
        banc.avancer().traiter(transition(demande, Transition.reponse(Optional.of(true), Optional.empty(), Optional.empty()), 1,
                ACHETEUR));
        banc.rattacher(destination.fournisseur());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> banc.avancer().traiter(refus(demande, 1)));
    }
}
