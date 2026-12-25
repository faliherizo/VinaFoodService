package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.FaireAvancerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.PreparerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RemplacerParametresControleCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ControlerSemaineRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireCommandeAFacturerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireDemandeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerDemandesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire.ControlerSemaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeAFacturerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleSemaineVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneControleeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.ACHETEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.VERIFICATRICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrôle hebdomadaire, références, commande à facturer, demandes et paramètres, sous la portée d'organisation (VF-21, EF-43). */
class RequetesControlePrixTest {

    private static final Pagination PREMIERE = new Pagination(1, 20);
    private static final String SEMAINE = "2026-W49";

    private final BancControlePrix banc = new BancControlePrix();
    private final ControlePrixFabrique.Destination nord = ControlePrixFabrique.Destination.nouvelle();
    private final CommandeFactureeVue attestee = banc.sources.commande("C-2026-0004", nord, Optional.of(JOUR), "3");
    private final CommandeFactureeVue enAttente = banc.sources.commande("C-2026-0005", nord, Optional.empty(), "0");

    RequetesControlePrixTest() {
        banc.sources.convenir(attestee, "88", SourcePrixConvenu.CONTRAT, Optional.of(q("2")));
        banc.sources.site(nord.site(), "Camp Nord (fictif)");
    }

    private FactureFournisseur facture(String numero, CommandeFactureeVue commande, LocalDate date, String prix) {
        FactureFournisseur.Entete gabarit = ControlePrixFabrique.entete(numero, date, new ControlePrixFabrique.Destination(
                new FournisseurId(commande.fournisseurId()), new SiteId(commande.siteId())));
        FactureFournisseur saisie = ControlePrixFabrique.facture(banc.locataire, new FactureFournisseur.Entete(gabarit.emission(),
                gabarit.fournisseur(), gabarit.fournisseurNom(), gabarit.site(), new CommandeRattachee(commande.id(), commande.numero()),
                gabarit.devise()), List.of(ControlePrixFabrique.ligne(new DenreeId(commande.articles().getFirst().denreeId()), "3", prix)));
        banc.registres.ajouter(saisie);
        return saisie;
    }

    private ControlerSemaineRequete semaine(Optional<UUID> fournisseur, Optional<UUID> site, boolean ecartsSeulement, Pagination pagination) {
        return new ControlerSemaineRequete(banc.locataire, Optional.of(SEMAINE), new ControlerSemaineRequete.Filtre(fournisseur, site,
                ecartsSeulement), pagination);
    }

    private DemandePrepareeVue demande(FactureFournisseur facture) {
        return banc.preparer().traiter(new PreparerDemandeCommande(banc.locataire, Optional.of(facture.id().valeur()),
                List.of(facture.lignes().getFirst().denree().valeur()), Optional.of("Prix au-dessus du contrat"), ACHETEUR));
    }

    private void emettre(DemandePrepareeVue demande) {
        banc.avancer().traiter(new FaireAvancerDemandeCommande(banc.locataire, new DemandeId(demande.id()),
                FaireAvancerDemandeCommande.Transition.emission(), VersionAgregat.INITIALE, VERIFICATRICE));
    }

    @Test
    void doitControlerLaSemaineEtPublierLesFacteursDeChaqueLigne() {
        // Arrange
        FactureFournisseur enEcart = facture("F-1", attestee, JOUR, "92");
        facture("F-2", enAttente, JOUR.plusDays(1), "92");
        facture("F-0", attestee, JOUR.minusDays(1), "92");
        DemandePrepareeVue demande = demande(enEcart);

        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE));

        // Assert
        assertThat(controle.semaine()).isEqualTo(new ControleSemaineVue.Semaine(SEMAINE, JOUR, JOUR.plusDays(6)));
        assertThat(controle.indicateurs().facturesControlees()).isEqualTo(1);
        assertThat(controle.indicateurs().lignesEnEcart()).isEqualTo(1);
        assertThat(controle.indicateurs().montantEnEcart()).isEqualByComparingTo("12.00");
        assertThat(controle.lignes().elements()).extracting(ligne -> ligne.controle().statut())
                .containsExactly(StatutLigneControlee.EN_ECART, StatutLigneControlee.SUSPENDU);
        LigneControleeVue ligne = controle.lignes().elements().getFirst();
        assertThat(ligne.facture().site().nom()).isEqualTo("Camp Nord (fictif)");
        assertThat(ligne.facture().livreeLe()).contains(JOUR);
        assertThat(ligne.facture().receptionAttestee()).isTrue();
        assertThat(ligne.controle().tolerances().pourcentage()).isEqualByComparingTo("2");
        assertThat(ligne.controle().suite()).contains(NatureAjustement.CREDIT);
        assertThat(ligne.demande()).get().satisfies(enCours -> {
            assertThat(enCours.id()).isEqualTo(demande.id());
            assertThat(enCours.etat()).isEqualTo(EtatAjustement.BROUILLON);
        });
        assertThat(banc.sources.achats()).isNotEmpty().allSatisfy(achat -> assertThat(achat.jour()).isEqualTo(JOUR));
    }

    @Test
    void doitControlerLePrixConvertiDUneFactureEtrangereEtPublierSonPrixDOrigineEtLeTaux() {
        // Arrange
        FactureFournisseur.Entete gabarit = ControlePrixFabrique.entete("F-USD", JOUR, new ControlePrixFabrique.Destination(
                new FournisseurId(attestee.fournisseurId()), new SiteId(attestee.siteId())));
        FactureFournisseur.Entete entete = new FactureFournisseur.Entete(gabarit.emission(), gabarit.fournisseur(), gabarit.fournisseurNom(),
                gabarit.site(), new CommandeRattachee(attestee.id(), attestee.numero()), new Devise("USD"));
        banc.registres.ajouter(ControlePrixFabrique.facture(banc.locataire, entete,
                List.of(ControlePrixFabrique.ligne(new DenreeId(attestee.articles().getFirst().denreeId()), "3", "64")),
                new TauxApplique(new Devise("USD"), Devise.CAD, JOUR.minusDays(3), q("1.375"))));

        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE));

        // Assert
        LigneControleeVue ligne = controle.lignes().elements().getFirst();
        assertThat(ligne.controle().statut()).isEqualTo(StatutLigneControlee.CONFORME);
        assertThat(ligne.article().prixFacture()).isEqualByComparingTo("88");
        assertThat(ligne.article().prixOrigine()).hasValueSatisfying(prix -> assertThat(prix).isEqualByComparingTo("64"));
        assertThat(ligne.facture().devise()).isEqualTo("CAD");
        assertThat(ligne.facture().conversion()).hasValueSatisfying(conversion -> {
            assertThat(conversion.devise()).isEqualTo("USD");
            assertThat(conversion.montant()).isEqualByComparingTo("192");
            assertThat(conversion.taux()).isEqualByComparingTo("1.375");
            assertThat(conversion.dateEffet()).isEqualTo(JOUR.minusDays(3));
        });
    }

    @Test
    void doitNeGarderQueLesLignesNonConformesEtPaginer() {
        // Arrange
        facture("F-1", attestee, JOUR, "88");
        facture("F-2", attestee, JOUR, "92");
        facture("F-3", enAttente, JOUR, "92");

        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), true, new Pagination(2, 1)));

        // Assert
        assertThat(controle.lignes().total()).isEqualTo(2);
        assertThat(controle.lignes().elements()).singleElement().satisfies(ligne -> assertThat(ligne.facture().numero()).isEqualTo("F-3"));
        assertThat(controle.indicateurs().facturesControlees()).isEqualTo(2);
    }

    @Test
    void doitRendreUneSemaineVideSansLireNiSitesNiDemandes() {
        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, new Pagination(3, 20)));

        // Assert
        assertThat(controle.lignes().elements()).isEmpty();
        assertThat(controle.indicateurs().montantEnEcart()).isEqualByComparingTo("0.00");
    }

    @Test
    void doitExigerUneSemaineIso() {
        // Arrange
        ControlerSemaineRequete sansSemaine = new ControlerSemaineRequete(banc.locataire, Optional.empty(),
                new ControlerSemaineRequete.Filtre(Optional.empty(), Optional.empty(), false), PREMIERE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.controler().traiter(sansSemaine));
    }

    @Test
    void doitRefuserUneSemaineDePlusDe300FacturesPlutotQueLaTronquer() {
        // Arrange
        IntStream.rangeClosed(0, ControlerSemaineGestionnaire.FACTURES_MAX).forEach(rang -> facture("F-" + rang, attestee, JOUR, "88"));

        // Act & Assert
        assertThatExceptionOfType(ControleTropVaste.class)
                .isThrownBy(() -> banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE)));
    }

    @Test
    void doitFiltrerParFournisseurEtParSite() {
        // Arrange
        facture("F-1", attestee, JOUR, "92");
        ControlePrixFabrique.Destination sud = ControlePrixFabrique.Destination.nouvelle();
        facture("F-2", banc.sources.commande("C-2026-0006", sud, Optional.of(JOUR), "3"), JOUR, "92");

        // Act
        ControleSemaineVue parFournisseur = banc.controler().traiter(semaine(Optional.of(sud.fournisseur().valeur()), Optional.empty(), false,
                PREMIERE));

        // Assert
        assertThat(parFournisseur.lignes().elements()).singleElement().satisfies(ligne -> {
            assertThat(ligne.facture().numero()).isEqualTo("F-2");
            assertThat(ligne.facture().site().nom()).isEmpty();
            assertThat(ligne.controle().statut()).isEqualTo(StatutLigneControlee.SANS_PRIX);
        });
        assertThat(banc.controler().traiter(semaine(Optional.empty(), Optional.of(nord.site().valeur()), false, PREMIERE)).lignes().elements())
                .singleElement().satisfies(ligne -> assertThat(ligne.facture().numero()).isEqualTo("F-1"));
    }

    @Test
    void doitBornerLePrestataireASesSites() {
        // Arrange
        facture("F-1", attestee, JOUR, "92");
        ControlePrixFabrique.Destination sud = ControlePrixFabrique.Destination.nouvelle();
        facture("F-2", banc.sources.commande("C-2026-0006", sud, Optional.of(JOUR), "3"), JOUR, "92");
        banc.restreindre(PermissionControlePrix.LIRE, nord.site().valeur());

        // Act
        ControleSemaineVue sesSites = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE));

        // Assert
        assertThat(sesSites.lignes().elements()).extracting(ligne -> ligne.facture().numero()).containsExactly("F-1");
        assertThat(banc.controler().traiter(semaine(Optional.empty(), Optional.of(sud.site().valeur()), false, PREMIERE)).lignes().total())
                .isZero();
        assertThat(banc.controler().traiter(semaine(Optional.empty(), Optional.of(nord.site().valeur()), false, PREMIERE)).lignes().total())
                .isEqualTo(1);
    }

    @Test
    void doitMontrerAuFournisseurSesSeulesFacturesSansSesBrouillons() {
        // Arrange
        FactureFournisseur sienne = facture("F-1", attestee, JOUR, "92");
        demande(sienne);
        ControlePrixFabrique.Destination autre = ControlePrixFabrique.Destination.nouvelle();
        facture("F-2", banc.sources.commande("C-2026-0006", autre, Optional.of(JOUR), "3"), JOUR, "92");
        banc.rattacher(nord.fournisseur());

        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE));

        // Assert
        assertThat(controle.lignes().elements()).singleElement().satisfies(ligne -> {
            assertThat(ligne.facture().numero()).isEqualTo("F-1");
            assertThat(ligne.demande()).isEmpty();
        });
        assertThat(banc.controler().traiter(semaine(Optional.of(autre.fournisseur().valeur()), Optional.empty(), false, PREMIERE)).lignes()
                .total()).isZero();
        assertThat(banc.controler().traiter(semaine(Optional.of(nord.fournisseur().valeur()), Optional.empty(), false, PREMIERE)).lignes()
                .total()).isEqualTo(1);
    }

    @Test
    void doitMontrerAuFournisseurSaDemandeUneFoisEmise() {
        // Arrange
        DemandePrepareeVue demande = demande(facture("F-1", attestee, JOUR, "92"));
        emettre(demande);
        banc.rattacher(nord.fournisseur());

        // Act
        ControleSemaineVue controle = banc.controler().traiter(semaine(Optional.empty(), Optional.empty(), false, PREMIERE));

        // Assert
        assertThat(controle.lignes().elements()).singleElement().satisfies(ligne -> assertThat(ligne.demande()).get()
                .satisfies(enCours -> assertThat(enCours.etat()).isEqualTo(EtatAjustement.EMISE)));
    }

    @Test
    void doitDonnerLesReferencesDuTenantEtLaSemaineCourante() {
        // Arrange
        facture("F-1", attestee, JOUR, "92");

        // Act
        ReferencesControleVue references = banc.references().traiter(new ReferencesControleRequete(banc.locataire));

        // Assert
        assertThat(references.perimetre()).isEqualTo(PerimetreControle.Nature.TENANT);
        assertThat(references.semaineCourante()).isEqualTo(SEMAINE);
        assertThat(references.fournisseurs()).singleElement().satisfies(fournisseur ->
                assertThat(fournisseur.id()).isEqualTo(nord.fournisseur().valeur()));
        assertThat(references.sites()).hasSize(1);
        assertThat(references.parametres()).isEqualTo(ProjectionControle.PAR_DEFAUT);
        assertThat(references.deviseTenue()).isEqualTo("CAD");
    }

    @Test
    void doitProposerLaDeviseDeTenueDuTenantALaSaisieDUneFacture() {
        // Arrange
        banc.tenirEn("USD");

        // Act
        ReferencesControleVue references = banc.references().traiter(new ReferencesControleRequete(banc.locataire));

        // Assert
        assertThat(references.deviseTenue()).isEqualTo("USD");
    }

    @Test
    void doitBornerLesReferencesAuxSitesDuPrestataire() {
        // Arrange
        banc.sources.site(ControlePrixFabrique.Destination.nouvelle().site(), "Cafétéria (fictive)");
        banc.restreindre(PermissionControlePrix.LIRE, nord.site().valeur());

        // Act
        ReferencesControleVue references = banc.references().traiter(new ReferencesControleRequete(banc.locataire));

        // Assert
        assertThat(references.perimetre()).isEqualTo(PerimetreControle.Nature.SITES);
        assertThat(references.sites()).singleElement().satisfies(site -> assertThat(site.id()).isEqualTo(nord.site().valeur()));
    }

    @Test
    void doitBornerLesReferencesDuFournisseurASonPropreNom() {
        // Arrange
        facture("F-1", attestee, JOUR, "92");
        facture("F-2", banc.sources.commande("C-2026-0006", ControlePrixFabrique.Destination.nouvelle(), Optional.of(JOUR), "3"), JOUR, "92");
        banc.rattacher(nord.fournisseur());

        // Act
        ReferencesControleVue references = banc.references().traiter(new ReferencesControleRequete(banc.locataire));

        // Assert
        assertThat(references.perimetre()).isEqualTo(PerimetreControle.Nature.FOURNISSEUR);
        assertThat(references.sites()).isEmpty();
        assertThat(references.fournisseurs()).singleElement().satisfies(fournisseur ->
                assertThat(fournisseur.id()).isEqualTo(nord.fournisseur().valeur()));
    }

    @Test
    void doitPresenterLaCommandeAFacturerAvecSesNoms() {
        // Arrange
        banc.sources.nommer(nord.fournisseur(), "Distribution Nord (fictive)");

        // Act
        Optional<CommandeAFacturerVue> commande = banc.lireCommande().traiter(new LireCommandeAFacturerRequete(banc.locataire, " C-2026-0004 "));

        // Assert
        assertThat(commande).get().satisfies(vue -> {
            assertThat(vue.commande()).isEqualTo(attestee);
            assertThat(vue.fournisseurNom()).isEqualTo("Distribution Nord (fictive)");
            assertThat(vue.siteNom()).isEqualTo("Camp Nord (fictif)");
        });
    }

    @Test
    void doitPresenterSansNomsUneCommandeDontLeFournisseurEtLeSiteSontInconnus() {
        // Arrange
        banc.sources.commande("C-2026-0009", ControlePrixFabrique.Destination.nouvelle(), Optional.empty(), "0");

        // Act
        Optional<CommandeAFacturerVue> commande = banc.lireCommande().traiter(new LireCommandeAFacturerRequete(banc.locataire, "C-2026-0009"));

        // Assert
        assertThat(commande).get().satisfies(vue -> {
            assertThat(vue.fournisseurNom()).isEmpty();
            assertThat(vue.siteNom()).isEmpty();
            assertThat(vue.commande().estAttestee()).isFalse();
        });
    }

    @Test
    void doitCacherUneCommandeHorsDeLaPorteeDeSaisie() {
        // Arrange
        banc.restreindre(PermissionControlePrix.SAISIR, UUID.randomUUID());

        // Act
        Optional<CommandeAFacturerVue> commande = banc.lireCommande().traiter(new LireCommandeAFacturerRequete(banc.locataire, "C-2026-0004"));

        // Assert
        assertThat(commande).isEmpty();
    }

    @Test
    void doitListerLesDemandesDuTenantFiltreesParEtat() {
        // Arrange
        DemandePrepareeVue emise = demande(facture("F-1", attestee, JOUR, "92"));
        emettre(emise);
        demande(facture("F-2", attestee, JOUR, "93"));

        // Act
        Page<DemandeVue> page = banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.of("EMISE"), Optional.empty(),
                PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(DemandeVue::id).containsExactly(emise.id());
        assertThat(banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.empty(), Optional.empty(), PREMIERE)).total())
                .isEqualTo(2);
    }

    @Test
    void doitRefuserUnEtatInconnu() {
        // Arrange
        ListerDemandesRequete inconnu = new ListerDemandesRequete(banc.locataire, Optional.of("OUVERTE"), Optional.empty(), PREMIERE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.lister().traiter(inconnu))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("etat", CriteresDemandes.ETAT_INVALIDE));
    }

    @Test
    void doitListerAuPrestataireLesDemandesDeSesSites() {
        // Arrange
        demande(facture("F-1", attestee, JOUR, "92"));
        banc.restreindre(PermissionControlePrix.LIRE, UUID.randomUUID());

        // Act
        Page<DemandeVue> page = banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.empty(), Optional.empty(), PREMIERE));

        // Assert
        assertThat(page.total()).isZero();
    }

    @Test
    void doitListerAuFournisseurSesSeulesDemandesEmises() {
        // Arrange
        DemandePrepareeVue emise = demande(facture("F-1", attestee, JOUR, "92"));
        emettre(emise);
        demande(facture("F-2", attestee, JOUR, "93"));
        banc.rattacher(nord.fournisseur());

        // Act
        Page<DemandeVue> page = banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.empty(), Optional.empty(), PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(DemandeVue::id).containsExactly(emise.id());
        assertThat(banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.empty(), Optional.of(UUID.randomUUID()),
                new Pagination(2, 5)))).satisfies(vide -> {
                    assertThat(vide.total()).isZero();
                    assertThat(vide.page()).isEqualTo(2);
                });
        assertThat(banc.lister().traiter(new ListerDemandesRequete(banc.locataire, Optional.empty(), Optional.of(nord.fournisseur().valeur()),
                PREMIERE)).total()).isEqualTo(1);
    }

    @Test
    void doitDetaillerUneDemandeSaufUnBrouillonAuFournisseurOuHorsPortee() {
        // Arrange
        DemandePrepareeVue brouillon = demande(facture("F-1", attestee, JOUR, "92"));
        DemandePrepareeVue emise = demande(facture("F-2", attestee, JOUR, "93"));
        emettre(emise);
        banc.rattacher(nord.fournisseur());

        // Act
        boolean voitLEmise = banc.lire().traiter(new LireDemandeRequete(banc.locataire, new DemandeId(emise.id()))).isPresent();

        // Assert
        assertThat(voitLEmise).isTrue();
        assertThat(banc.lire().traiter(new LireDemandeRequete(banc.locataire, new DemandeId(brouillon.id())))).isEmpty();
        banc.rattacher(new FournisseurId(UUID.randomUUID()));
        assertThat(banc.lire().traiter(new LireDemandeRequete(banc.locataire, new DemandeId(emise.id())))).isEmpty();
    }

    @Test
    void doitDetaillerUnBrouillonAuTenant() {
        // Arrange
        DemandePrepareeVue brouillon = demande(facture("F-1", attestee, JOUR, "92"));

        // Act
        boolean voitLeBrouillon = banc.lire().traiter(new LireDemandeRequete(banc.locataire, new DemandeId(brouillon.id()))).isPresent();

        // Assert
        assertThat(voitLeBrouillon).isTrue();
    }

    @Test
    void doitLireLesParametresEnregistresOuParDefaut() {
        // Arrange
        boolean parDefaut = banc.lireParametres().traiter(new LireParametresControleRequete(banc.locataire)).orElseThrow()
                .equals(ProjectionControle.PAR_DEFAUT);
        banc.remplacerParametres().traiter(new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.of(q("1")), Optional.of(q("5")), Optional.of(q("1000")),
                        Optional.of("ACHETEUR")), ACHETEUR));

        // Act
        var parametres = banc.lireParametres().traiter(new LireParametresControleRequete(banc.locataire));

        // Assert
        assertThat(parDefaut).isTrue();
        assertThat(parametres).get().satisfies(vue -> {
            assertThat(vue.tolerancePourcentage()).isEqualByComparingTo("1");
            assertThat(vue.reponseDemandes()).isEqualTo("ACHETEUR");
            assertThat(vue.version()).isEqualTo(1);
        });
    }

    @Test
    void doitRefuserDesParametresManquants() {
        // Arrange
        RemplacerParametresControleCommande sansValeurs = new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()), ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.remplacerParametres().traiter(sansValeurs))
                .extracting(ValidationEchouee::erreurs).asList().hasSize(2);
    }

    @Test
    void doitRefuserUnCanalDeReponseInconnu() {
        // Arrange
        RemplacerParametresControleCommande inconnu = new RemplacerParametresControleCommande(banc.locataire, VersionAgregat.INITIALE,
                new RemplacerParametresControleCommande.Valeurs(Optional.of(q("1")), Optional.of(q("5")), Optional.empty(), Optional.of("TOUS")),
                ACHETEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.remplacerParametres().traiter(inconnu))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("reponseDemandes", ReponseDemandes.INVALIDE));
    }

    @Test
    void doitRefuserLaPorteeQuandLaPermissionNeVautSurAucunSite() {
        // Arrange
        PorteeControle portee = new PorteeControle(new PorteeUtilisateur() {
            @Override
            public Optional<Set<UUID>> installationsAutorisees(String permission) {
                return Optional.of(Set.of());
            }

            @Override
            public boolean detient(String permission) {
                return true;
            }
        });

        // Act & Assert
        assertThatExceptionOfType(ControleHorsPortee.class).isThrownBy(() -> portee.perimetre(PermissionControlePrix.LIRE));
    }
}
