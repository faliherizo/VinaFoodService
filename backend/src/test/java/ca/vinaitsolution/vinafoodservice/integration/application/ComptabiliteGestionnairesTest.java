package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ChargerDonneesComptablesCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RelancerEnvoiComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RetirerCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesComptablesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.TesterConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ChargerDonneesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirCorrespondanceComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RelancerEnvoiComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RetirerCorrespondanceComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesComptablesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TesterConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteComptableNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CollectionsAbsentes;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ObjetInterneInconnu;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Commandes du connecteur financier (VF-27) : réglage contre les hôtes autorisés et les stratégies offertes, essai, chargement manuel,
 * correspondances vers des objets connus du tenant, relance, programmation idempotente des écritures, service des échanges dus ;
 * chacune réservée à une portée sur tout le tenant.
 */
class ComptabiliteGestionnairesTest {

    private final ComptabiliteEssai essai = new ComptabiliteEssai();

    private ReglerConnecteurComptableGestionnaire regler() {
        return new ReglerConnecteurComptableGestionnaire(essai.memoire, essai.hotes, new ReglerConnecteurComptableGestionnaire.Services(
                essai.portee(), essai.passerelles, essai.horloge));
    }

    private static ReglerConnecteurComptableCommande.Saisie saisie(String protocole, List<String> capacites, int budgets, int factures) {
        return new ReglerConnecteurComptableCommande.Saisie(Optional.of(protocole), Optional.of(ComptabiliteFabrique.ADRESSE),
                Optional.of(ComptabiliteFabrique.JETON), Optional.of(ComptabiliteFabrique.SECRET), capacites,
                new ReglerConnecteurComptableCommande.Cadences(Optional.of(budgets), Optional.of(factures)), true);
    }

    private ReglerConnecteurComptableCommande reglage(ReglerConnecteurComptableCommande.Saisie saisie) {
        return new ReglerConnecteurComptableCommande(essai.locataire, saisie, VersionAgregat.INITIALE, EchangesFabrique.AUTEUR);
    }

    private DefinirCorrespondanceComptableGestionnaire definir() {
        return new DefinirCorrespondanceComptableGestionnaire(essai.memoire, new DefinirCorrespondanceComptableGestionnaire.Objets(
                essai.sites(), essai.fournisseurs(), essai.denrees()), essai.portee());
    }

    private DefinirCorrespondanceComptableCommande correspondance(String type, UUID interne) {
        return new DefinirCorrespondanceComptableCommande(essai.locataire, type, "CC100", Optional.of(interne), EchangesFabrique.AUTEUR);
    }

    private static EcritureComptableVue ecriture(EcritureComptableVue.Nature nature, UUID fait) {
        return new EcritureComptableVue(nature, new EcritureComptableVue.PieceComptable(fait, "C-2026-0042", LocalDate.parse("2026-12-01")),
                new EcritureComptableVue.ImputationComptable(UUID.randomUUID(), UUID.randomUUID()),
                new EcritureComptableVue.SommeComptable(new BigDecimal("10.005"), "CAD"));
    }

    @Test
    void doitReglerLeConnecteurEtPlanifierChaqueChargementAssure() {
        // Arrange
        essai.autoriserHote();

        // Act
        VersionEnregistreeVue version = regler().traiter(reglage(saisie(ComptabiliteEssai.PROTOCOLE, List.of("BUDGETS", "ENGAGEMENTS"),
                24, 0)));

        // Assert
        ConnecteurComptableVue vue = essai.memoire.connecteur(essai.locataire).orElseThrow();
        assertThat(version.version()).isEqualTo(1L);
        assertThat(vue.prochains()).isEqualTo(new ConnecteurComptableVue.ProchainsChargementsVue(Optional.of(EchangesFabrique.LE),
                Optional.empty(), Optional.empty()));
    }

    @Test
    void doitCollecterToutesLesErreursDuReglage() {
        // Arrange
        ReglerConnecteurComptableCommande.Saisie saisie = new ReglerConnecteurComptableCommande.Saisie(Optional.of("inconnu"),
                Optional.of("http://non-chiffre.example"), Optional.of("pas une adresse"), Optional.of("Secret Invalide"),
                List.of("BUDGETS", "INCONNUE"), new ReglerConnecteurComptableCommande.Cadences(Optional.of(500), Optional.of(-1)), true);
        ReglerConnecteurComptableGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(reglage(saisie)))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactlyInAnyOrder("protocole",
                        "adresse", "jeton", "secret", "frequenceBudgetsHeures", "frequenceFacturesHeures", "capacites"));
    }

    @Test
    void doitExigerUneAdressePourUneStrategieReseau() {
        // Arrange
        ReglerConnecteurComptableCommande.Saisie saisie = new ReglerConnecteurComptableCommande.Saisie(Optional.of(
                ComptabiliteEssai.PROTOCOLE), Optional.of("  "), Optional.empty(), Optional.empty(), List.of("BUDGETS"),
                new ReglerConnecteurComptableCommande.Cadences(Optional.empty(), Optional.empty()), true);
        ReglerConnecteurComptableGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(reglage(saisie)))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("adresse"));
    }

    @Test
    void doitExigerUnProtocole() {
        // Arrange
        ReglerConnecteurComptableCommande.Saisie saisie = new ReglerConnecteurComptableCommande.Saisie(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), List.of("BUDGETS"), new ReglerConnecteurComptableCommande.Cadences(Optional.empty(),
                Optional.empty()), true);
        ReglerConnecteurComptableGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(reglage(saisie)))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("protocole"));
    }

    @Test
    void doitReglerLaDemonstrationSansReseauNiPlanification() {
        // Arrange
        ReglerConnecteurComptableCommande.Saisie saisie = new ReglerConnecteurComptableCommande.Saisie(Optional.of("demonstration"),
                Optional.empty(), Optional.empty(), Optional.empty(), List.of("FACTURES"), new ReglerConnecteurComptableCommande.Cadences(
                Optional.empty(), Optional.empty()), false);

        // Act
        regler().traiter(reglage(saisie));

        // Assert
        assertThat(essai.memoire.connecteur(essai.locataire).orElseThrow().prochains()).isEqualTo(
                new ConnecteurComptableVue.ProchainsChargementsVue(Optional.empty(), Optional.empty(), Optional.empty()));
    }

    @Test
    void doitReserverLeReglageAUnePorteeSurToutLeTenant() {
        // Arrange
        essai.restreindre(PermissionIntegration.CONNECTER.code(), essai.site);
        ReglerConnecteurComptableGestionnaire gestionnaire = regler();
        ReglerConnecteurComptableCommande commande = reglage(saisie("demonstration", List.of("BUDGETS"), 0, 0));

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitReussirLEssaiDeConnexion() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);

        // Act
        ResultatEchangeVue resultat = new TesterConnecteurComptableGestionnaire(essai.memoire, essai.passerelles, essai.suivi(),
                essai.portee()).traiter(new TesterConnecteurComptableCommande(essai.locataire));

        // Assert
        assertThat(resultat).isEqualTo(new ResultatEchangeVue("TEST", "SUCCES", Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRendreLeCodeDEchecDeLEssaiEtNoterLaSante() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);
        essai.strategie.echouer(EchangeEchoue.AUTHENTIFICATION_REFUSEE);

        // Act
        ResultatEchangeVue resultat = new TesterConnecteurComptableGestionnaire(essai.memoire, essai.passerelles, essai.suivi(),
                essai.portee()).traiter(new TesterConnecteurComptableCommande(essai.locataire));

        // Assert
        assertThat(resultat.code()).contains(EchangeEchoue.AUTHENTIFICATION_REFUSEE);
        assertThat(essai.memoire.sante(essai.locataire).echecsConsecutifs()).isEqualTo(1);
    }

    @Test
    void doitNommerLesCollectionsDuProfilAbsentesDesMetadonnees() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);
        essai.strategie.echouer(new CollectionsAbsentes(List.of("Budgets", "Commitments")));

        // Act
        ResultatEchangeVue resultat = new TesterConnecteurComptableGestionnaire(essai.memoire, essai.passerelles, essai.suivi(),
                essai.portee()).traiter(new TesterConnecteurComptableCommande(essai.locataire));

        // Assert
        assertThat(resultat).isEqualTo(new ResultatEchangeVue("TEST", "ECHEC", Optional.of(CollectionsAbsentes.CODE), Optional.empty(),
                List.of("Budgets", "Commitments")));
    }

    @Test
    void doitExigerUnConnecteurPourLEssai() {
        // Arrange
        TesterConnecteurComptableGestionnaire gestionnaire = new TesterConnecteurComptableGestionnaire(essai.memoire, essai.passerelles,
                essai.suivi(), essai.portee());
        TesterConnecteurComptableCommande commande = new TesterConnecteurComptableCommande(essai.locataire);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurComptableIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitChargerALaDemandeEtRendreLeBilan() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        essai.strategie.programmer(List.of(new BudgetExterneVue("BUD-1", "CC100", 2026, List.of(BigDecimal.TEN), "CAD")), List.of(),
                List.of());

        // Act
        ChargementComptableVue chargement = new ChargerDonneesComptablesGestionnaire(essai.memoire, essai.importation(), essai.portee())
                .traiter(new ChargerDonneesComptablesCommande(essai.locataire, Optional.of("BUDGETS")));

        // Assert
        assertThat(List.of(chargement.type(), chargement.declenchement(), chargement.compteurs().importees()))
                .containsExactly("BUDGETS", "MANUEL", 1);
    }

    @Test
    void doitRefuserUnChargementQueLeConnecteurNAssurePas() {
        // Arrange
        essai.regler(Set.of(CapaciteComptable.ENGAGEMENTS), true);
        ChargerDonneesComptablesGestionnaire gestionnaire = new ChargerDonneesComptablesGestionnaire(essai.memoire, essai.importation(),
                essai.portee());
        ChargerDonneesComptablesCommande commande = new ChargerDonneesComptablesCommande(essai.locataire, Optional.of("PAIEMENTS"));

        // Act & Assert
        assertThatExceptionOfType(CapaciteComptableNonOfferte.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserUnTypeDeChargementInconnu() {
        // Arrange
        ChargerDonneesComptablesGestionnaire gestionnaire = new ChargerDonneesComptablesGestionnaire(essai.memoire, essai.importation(),
                essai.portee());
        ChargerDonneesComptablesCommande commande = new ChargerDonneesComptablesCommande(essai.locataire, Optional.of("GRAND_LIVRE"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitExigerUnConnecteurPourCharger() {
        // Arrange
        ChargerDonneesComptablesGestionnaire gestionnaire = new ChargerDonneesComptablesGestionnaire(essai.memoire, essai.importation(),
                essai.portee());
        ChargerDonneesComptablesCommande commande = new ChargerDonneesComptablesCommande(essai.locataire, Optional.of("BUDGETS"));

        // Act & Assert
        assertThatExceptionOfType(ConnecteurComptableIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitFaireCorrespondreUnCentreDeCoutsAUnSiteConnu() {
        // Act
        definir().traiter(correspondance("CENTRE_COUTS", essai.site));

        // Assert
        assertThat(essai.memoire.table(essai.locataire).correspondances()).containsExactly(new Correspondance(
                TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), essai.site));
    }

    @Test
    void doitFaireCorrespondreUnFournisseurConnuEtUnArticle() {
        // Arrange
        UUID denree = essai.denree;
        definir().traiter(correspondance("FOURNISSEUR", essai.fournisseur));

        // Act
        definir().traiter(correspondance("ARTICLE", denree));

        // Assert
        assertThat(essai.memoire.table(essai.locataire).correspondances()).extracting(Correspondance::interne)
                .containsExactly(essai.fournisseur, denree);
    }

    @Test
    void doitRefuserUnSiteInconnuDuTenant() {
        // Arrange
        DefinirCorrespondanceComptableGestionnaire gestionnaire = definir();
        DefinirCorrespondanceComptableCommande commande = correspondance("CENTRE_COUTS", UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ObjetInterneInconnu.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserUnArticleVersUneDenreeInexistante() {
        // Arrange
        DefinirCorrespondanceComptableGestionnaire gestionnaire = definir();
        DefinirCorrespondanceComptableCommande commande = correspondance("ARTICLE", UUID.randomUUID());

        // Act
        Throwable refus = catchThrowable(() -> gestionnaire.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ObjetInterneInconnu.class);
        assertThat(essai.memoire.table(essai.locataire).correspondances()).isEmpty();
    }

    @Test
    void doitRechargerToutLEchangeSansDepuisQuandLeChargementEstComplet() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);
        essai.strategie.programmer(List.of(new BudgetExterneVue("BUD-1", "CC100", 2026, List.of(BigDecimal.TEN), "CAD")), List.of(),
                List.of());
        ChargerDonneesComptablesGestionnaire gestionnaire = new ChargerDonneesComptablesGestionnaire(essai.memoire, essai.importation(),
                essai.portee());
        ChargementComptableVue quarantaine = gestionnaire.traiter(new ChargerDonneesComptablesCommande(essai.locataire,
                Optional.of("BUDGETS")));
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        essai.horloge.avancer(java.time.Duration.ofMinutes(1));
        ChargementComptableVue incremental = gestionnaire.traiter(new ChargerDonneesComptablesCommande(essai.locataire,
                Optional.of("BUDGETS")));

        // Act
        ChargementComptableVue complet = gestionnaire.traiter(new ChargerDonneesComptablesCommande(essai.locataire,
                Optional.of("BUDGETS"), true));

        // Assert
        assertThat(quarantaine.compteurs().rejetees()).isEqualTo(1);
        assertThat(essai.strategie.depuis()).hasSize(3).last().isEqualTo(Optional.empty());
        assertThat(essai.strategie.depuis().get(1)).isPresent();
        assertThat(List.of(incremental.periode().complet(), complet.periode().complet())).containsExactly(false, true);
        assertThat(complet.compteurs().lues()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnFournisseurInconnuDuTenant() {
        // Arrange
        DefinirCorrespondanceComptableGestionnaire gestionnaire = definir();
        DefinirCorrespondanceComptableCommande commande = correspondance("FOURNISSEUR", UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ObjetInterneInconnu.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitCollecterLesErreursDUneCorrespondance() {
        // Arrange
        DefinirCorrespondanceComptableGestionnaire gestionnaire = definir();
        DefinirCorrespondanceComptableCommande commande = new DefinirCorrespondanceComptableCommande(essai.locataire, "COMPTE", " ",
                Optional.empty(), EchangesFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("type", "code", "interne"));
    }

    @Test
    void doitRetirerUneCorrespondance() {
        // Arrange
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);

        // Act
        new RetirerCorrespondanceComptableGestionnaire(essai.memoire, essai.portee()).traiter(new RetirerCorrespondanceComptableCommande(
                essai.locataire, "CENTRE_COUTS", "CC100", EchangesFabrique.AUTEUR));

        // Assert
        assertThat(essai.memoire.table(essai.locataire).correspondances()).isEmpty();
    }

    @Test
    void doitSignalerLeRetraitDUneCorrespondanceAbsente() {
        // Arrange
        RetirerCorrespondanceComptableGestionnaire gestionnaire = new RetirerCorrespondanceComptableGestionnaire(essai.memoire,
                essai.portee());
        RetirerCorrespondanceComptableCommande commande = new RetirerCorrespondanceComptableCommande(essai.locataire, "ARTICLE", "X",
                EchangesFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRelancerUnEnvoiAbandonne() {
        // Arrange
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.memoire.programmer(envoi);
        essai.memoire.enregistrer(ComptabiliteFabrique.abandonne(envoi, EchangesFabrique.LE));

        // Act
        new RelancerEnvoiComptableGestionnaire(essai.memoire, essai.portee(), essai.horloge).traiter(new RelancerEnvoiComptableCommande(
                essai.locataire, envoi.id()));

        // Assert
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi().etat()).isEqualTo(EtatEnvoi.EN_ATTENTE);
    }

    @Test
    void doitSignalerLaRelanceDUnEnvoiInconnu() {
        // Arrange
        RelancerEnvoiComptableGestionnaire gestionnaire = new RelancerEnvoiComptableGestionnaire(essai.memoire, essai.portee(),
                essai.horloge);
        RelancerEnvoiComptableCommande commande = new RelancerEnvoiComptableCommande(essai.locataire,
                new EnvoiComptableId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(EnvoiComptableIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitProgrammerUneEcritureAssureeUneSeuleFoisEtArrondirAuCent() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);
        UUID fait = UUID.randomUUID();
        ProgrammerEnvoiComptableGestionnaire gestionnaire = new ProgrammerEnvoiComptableGestionnaire(essai.memoire, essai.memoire,
                essai.identifiants(), essai.horloge);
        boolean premier = gestionnaire.traiter(new ProgrammerEnvoiComptableCommande(essai.locataire, ecriture(
                EcritureComptableVue.Nature.DEMANDE_CREDIT, fait)));

        // Act
        boolean second = gestionnaire.traiter(new ProgrammerEnvoiComptableCommande(essai.locataire, ecriture(
                EcritureComptableVue.Nature.DEMANDE_CREDIT, fait)));

        // Assert
        assertThat(List.of(premier, second)).containsExactly(true, false);
        assertThat(essai.memoire.reserver(essai.locataire, EchangesFabrique.LE, Duration.ofMinutes(1), 5)).singleElement()
                .satisfies(envoi -> assertThat(envoi.objet().contenu().montant()).isEqualByComparingTo("10.01"));
    }

    @Test
    void doitNeRienProgrammerQueLeConnecteurNAssurePas() {
        // Arrange
        essai.regler(Set.of(CapaciteComptable.BUDGETS), true);
        ProgrammerEnvoiComptableGestionnaire gestionnaire = new ProgrammerEnvoiComptableGestionnaire(essai.memoire, essai.memoire,
                essai.identifiants(), essai.horloge);

        // Act
        boolean programme = gestionnaire.traiter(new ProgrammerEnvoiComptableCommande(essai.locataire, ecriture(
                EcritureComptableVue.Nature.ENGAGEMENT, UUID.randomUUID())));

        // Assert
        assertThat(programme).isFalse();
    }

    @Test
    void doitServirLesChargementsEchusPuisLesEnvoisDus() {
        // Arrange
        essai.regler(Set.of(CapaciteComptable.BUDGETS, CapaciteComptable.ENGAGEMENTS), true);
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC200", envoi.objet().contenu().site());
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F200", envoi.objet().contenu().fournisseur());
        essai.memoire.programmer(envoi);
        ServirEchangesComptablesDusGestionnaire gestionnaire = new ServirEchangesComptablesDusGestionnaire(
                new ServirEchangesComptablesDusGestionnaire.Sources(essai.memoire, essai.memoire), essai.importation(),
                essai.expedition(), essai.horloge);

        // Act
        gestionnaire.traiter(new ServirEchangesComptablesDusCommande(essai.locataire));

        // Assert
        assertThat(essai.memoire.chargements(essai.locataire, ComptabiliteEssai.PREMIERE).total()).isEqualTo(1);
        assertThat(essai.memoire.connecteur(essai.locataire).orElseThrow().prochains().budgets())
                .contains(EchangesFabrique.LE.plus(Duration.ofHours(24)));
        assertThat(essai.memoire.charger(essai.locataire, envoi.id()).orElseThrow().suivi().etat()).isEqualTo(EtatEnvoi.ENVOYE);
    }

    @Test
    void doitNeRienChargerSansConnecteur() {
        // Arrange
        ServirEchangesComptablesDusGestionnaire gestionnaire = new ServirEchangesComptablesDusGestionnaire(
                new ServirEchangesComptablesDusGestionnaire.Sources(essai.memoire, essai.memoire), essai.importation(),
                essai.expedition(), essai.horloge);

        // Act
        gestionnaire.traiter(new ServirEchangesComptablesDusCommande(essai.locataire));

        // Assert
        assertThat(essai.strategie.appels()).isZero();
    }
}
