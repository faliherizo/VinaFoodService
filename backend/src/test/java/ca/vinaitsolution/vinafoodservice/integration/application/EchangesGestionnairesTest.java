package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirHotesAutorisesCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RelancerEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RetirerEnvoisBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.TesterConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.TirerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirHotesAutorisesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReprendreEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReglerConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RelancerEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RetirerEnvoisBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TesterConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.TirerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonsDepassesVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneBonVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.FournisseurNonConnectable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAbandonne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.evenement.EnvoiBonAccuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Gestionnaires des connecteurs fournisseurs (VF-28, EF-09, EF-37) : réglage validé et réservé à tout le tenant, hôtes autorisés,
 * tirage des prix appliqué par la tarification (quarantaine, refus), essai, boîte d'envoi des bons (idempotence, reprises bornées,
 * disjoncteur), relance, service planifié.
 */
class EchangesGestionnairesTest {

    private final EchangesEssai essai = new EchangesEssai();
    private final LocataireId locataire = EchangesFabrique.locataire();
    private final FournisseurId fournisseur = essai.fournisseurConnu();

    private ReglerConnecteurGestionnaire regler() {
        return new ReglerConnecteurGestionnaire(essai.memoire, essai.memoire, essai.fournisseurs(), new ReglerConnecteurGestionnaire.Services(
                essai.portee(), essai.disponibles, essai.horloge));
    }

    private static ReglerConnecteurCommande.Saisie saisie(String protocole, String adresse, List<String> capacites) {
        return new ReglerConnecteurCommande.Saisie(Optional.ofNullable(protocole), Optional.ofNullable(adresse),
                Optional.of("fournisseur-essai"), capacites, Optional.of(0), true);
    }

    private ReglerConnecteurCommande reglage(ReglerConnecteurCommande.Saisie saisie, long versionLue) {
        return new ReglerConnecteurCommande(locataire, fournisseur, saisie, new VersionAgregat(versionLue), EchangesFabrique.AUTEUR);
    }

    private Connecteur connecte(String protocole, Capacite... capacites) {
        Connecteur connecteur = EchangesFabrique.connecteur(locataire, fournisseur, protocole, Set.of(capacites));
        essai.memoire.enregistrer(connecteur, VersionAgregat.INITIALE);
        return connecteur;
    }

    private TirerListePrixGestionnaire tirer() {
        return new TirerListePrixGestionnaire(essai.memoire, essai.tirage(), essai.portee());
    }

    private BonAEnvoyerVue bon(UUID commande) {
        return new BonAEnvoyerVue(commande, EchangesFabrique.NUMERO_COMMANDE, fournisseur.valeur(), UUID.randomUUID(),
                LocalDate.of(2026, 12, 3), List.of(new LigneBonVue("DN-44120", "Poitrine de poulet", "Caisse", BigDecimal.TWO,
                new BigDecimal("88.00"))), 0);
    }

    private BonAEnvoyerVue avenant(UUID commande, int numero) {
        BonAEnvoyerVue origine = bon(commande);
        return new BonAEnvoyerVue(commande, origine.numero(), origine.fournisseur(), origine.site(), origine.livraisonLe(),
                origine.lignes(), numero);
    }

    private ReprendreEnvoiBonGestionnaire reprendre() {
        return new ReprendreEnvoiBonGestionnaire(essai.memoire, programmer(), essai.horloge);
    }

    private ProgrammerEnvoiBonGestionnaire programmer() {
        return new ProgrammerEnvoiBonGestionnaire(essai.memoire, essai.memoire, bon -> "{\"numeroCommande\":\"" + bon.numero() + "\"}",
                new ProgrammerEnvoiBonGestionnaire.Outils(UUID::randomUUID, essai.horloge));
    }

    private EnvoiBon programme() {
        programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(UUID.randomUUID())));
        return essai.memoire.envois(locataire, Optional.empty(), EchangesEssai.PREMIERE).elements().stream()
                .map(vue -> essai.memoire.charger(locataire, new EnvoiBonId(vue.id())).orElseThrow()).findFirst().orElseThrow();
    }

    private ServirEchangesDusGestionnaire servir() {
        return new ServirEchangesDusGestionnaire(new ServirEchangesDusGestionnaire.Sources(essai.memoire, essai.memoire), essai.tirage(),
                essai.expedition(), essai.horloge);
    }

    @Test
    void doitReglerUnConnecteurSurUnHoteAutorise() {
        // Arrange
        essai.autoriserHote(locataire);

        // Act
        VersionEnregistreeVue version = regler().traiter(reglage(saisie("rest-json", EchangesFabrique.ADRESSE, List.of("PRIX", "BONS")), 0));

        // Assert
        assertThat(List.of(version.version(), essai.memoire.charger(locataire, fournisseur).orElseThrow().parametres().capacites()))
                .containsExactly(1L, Set.of(Capacite.PRIX, Capacite.BONS));
    }

    @Test
    void doitCollecterToutesLesErreursDeSaisie() {
        // Arrange
        ReglerConnecteurCommande.Saisie saisie = new ReglerConnecteurCommande.Saisie(Optional.of("inconnu"),
                Optional.of("http://x.example"), Optional.of("Secret!"), List.of("PRIX", "FACTURES"), Optional.of(200), true);
        ReglerConnecteurGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(reglage(saisie, 0)))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("champ")
                        .containsExactlyInAnyOrder("protocole", "adresse", "secret", "frequenceHeures", "capacites"));
    }

    @Test
    void doitExigerUneAdressePourUneStrategieReseau() {
        // Arrange
        ReglerConnecteurGestionnaire gestionnaire = regler();
        ReglerConnecteurCommande commande = reglage(saisie("rest-json", " ", List.of("PRIX")), 0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly("integration.echanges.adresse-requise"));
    }

    @Test
    void doitReglerSansAdresseNiFrequenceUneStrategieSansReseau() {
        // Arrange
        ReglerConnecteurCommande.Saisie saisie = new ReglerConnecteurCommande.Saisie(Optional.of("demonstration"), Optional.empty(),
                Optional.empty(), List.of("PRIX"), Optional.empty(), false);

        // Act
        regler().traiter(reglage(saisie, 0));

        // Assert
        assertThat(essai.memoire.charger(locataire, fournisseur).orElseThrow().parametres().actif()).isFalse();
    }

    @Test
    void doitRefuserUnProtocoleAbsent() {
        // Arrange
        ReglerConnecteurGestionnaire gestionnaire = regler();
        ReglerConnecteurCommande commande = reglage(saisie(null, null, List.of("PRIX")), 0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("champ").containsExactly("protocole"));
    }

    @Test
    void doitRefuserUnReglageIncoherent() {
        // Arrange
        ReglerConnecteurCommande.Saisie saisie = new ReglerConnecteurCommande.Saisie(Optional.of("demonstration"), Optional.empty(),
                Optional.empty(), List.of("AVIS"), Optional.empty(), true);
        ReglerConnecteurGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(reglage(saisie, 0)))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(Connecteur.SECRET_REQUIS));
    }

    @Test
    void doitRefuserUnFournisseurInconnuDeLOrganisation() {
        // Arrange
        ReglerConnecteurCommande commande = new ReglerConnecteurCommande(locataire, EchangesFabrique.fournisseur(),
                saisie("demonstration", null, List.of("PRIX")), VersionAgregat.INITIALE, EchangesFabrique.AUTEUR);
        ReglerConnecteurGestionnaire gestionnaire = regler();

        // Act & Assert
        assertThatExceptionOfType(FournisseurNonConnectable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitReserverLeReglageAUnePorteeSurToutLeTenant() {
        // Arrange
        essai.restreindre("integration.connecter");
        ReglerConnecteurGestionnaire gestionnaire = regler();
        ReglerConnecteurCommande commande = reglage(saisie("demonstration", null, List.of("PRIX")), 0);

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitDefinirLesHotesAutorisesSurLaVersionLue() {
        // Arrange
        DefinirHotesAutorisesGestionnaire gestionnaire = new DefinirHotesAutorisesGestionnaire(essai.memoire, essai.portee(), essai.horloge);

        // Act
        VersionEnregistreeVue version = gestionnaire.traiter(new DefinirHotesAutorisesCommande(locataire, List.of("API.fictif.example"),
                VersionAgregat.INITIALE, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(version.version(), essai.memoire.charger(locataire).hotes().motifs()))
                .containsExactly(1L, Set.of("api.fictif.example"));
    }

    @Test
    void doitTirerLesPrixEtLesFaireAppliquerParLaTarification() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(resultat.resultat(), resultat.code(), essai.recues().getFirst().liste().prix().size(),
                essai.memoire.journal().getFirst().resume().volume())).containsExactly("SUCCES", Optional.empty(), 2, 2);
    }

    @Test
    void doitSignalerLesLignesMisesEnQuarantaine() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.appliquer(new ListePrixAppliqueeVue(UUID.randomUUID(), "EN_QUARANTAINE", 2, 1, 0));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(resultat.code(), essai.memoire.journal().getFirst().resume().quarantaine()))
                .containsExactly(Optional.of(TirageListesPrix.QUARANTAINE), 1);
    }

    @Test
    void doitTraduireLeRefusDeValidationDeLaTarificationEnEchec() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.refuser(ValidationEchouee.surLeChamp("fichier", "tarification.chargement.vide"));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(resultat.resultat(), resultat.code())).containsExactly("ECHEC", Optional.of("tarification.chargement.vide"));
    }

    @Test
    void doitTraduireUnRefusMetierDeLaTarificationEnListeRefusee() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.refuser(new RegleMetierViolee("tarification.liste.verrouillee"));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(resultat.code()).contains(TirageListesPrix.LISTE_REFUSEE);
    }

    @Test
    void doitTransmettreUnEchecDeLaTarificationDejaTraduit() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.refuser(new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(resultat.code()).contains(EchangeEchoue.REPONSE_ILLISIBLE);
    }

    @Test
    void doitConsignerUnTirageEchoueEtNoterLaSante() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.strategie.echouer(Optional.of(EchangeEchoue.DELAI));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(resultat.code(), essai.memoire.journal().getFirst().nature().resultat(),
                essai.memoire.sante(locataire, fournisseur).echecsConsecutifs())).containsExactly(Optional.of(EchangeEchoue.DELAI),
                ResultatEchange.ECHEC, 1);
    }

    @Test
    void doitNePasAppelerLeFournisseurQuandLeDisjoncteurEstOuvert() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);
        essai.memoire.noterSante(locataire, fournisseur, new SanteConnecteur(Optional.empty(), Optional.empty(), 3,
                Optional.of(EchangesFabrique.LE.plusSeconds(60)), Optional.empty()));

        // Act
        ResultatEchangeVue resultat = tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(List.of(resultat.code(), essai.strategie.appels(), essai.memoire.journal()))
                .containsExactly(Optional.of(EchangeEchoue.DISJONCTEUR), List.of(), List.of());
    }

    @Test
    void doitReprogrammerLeTirageSelonLaFrequence() {
        // Arrange
        Connecteur.Parametres parametres = new Connecteur.Parametres(new CodeProtocole("demonstration"), Optional.empty(), Optional.empty(), Set.of(Capacite.PRIX),
                new FrequenceTirage(24), true);
        essai.memoire.enregistrer(Connecteur.regler(locataire, fournisseur, new Connecteur.Reglage(parametres, HotesAutorises.AUCUN),
                EchangesFabrique.modification(0)),
                VersionAgregat.INITIALE);

        // Act
        tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(essai.memoire.sante(locataire, fournisseur).prochainTirage()).contains(EchangesFabrique.LE.plus(Duration.ofHours(24)));
    }

    @Test
    void doitRefuserDeTirerSansConnecteur() {
        // Arrange
        TirerListePrixGestionnaire gestionnaire = tirer();
        TirerListePrixCommande commande = new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserDeTirerAUnConnecteurQuiNAssurePasLesPrix() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        TirerListePrixGestionnaire gestionnaire = tirer();
        TirerListePrixCommande commande = new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(CapaciteNonOfferte.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitEssayerUnConnecteur() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        TesterConnecteurGestionnaire gestionnaire = new TesterConnecteurGestionnaire(essai.memoire, essai.disponibles, essai.suivi(),
                essai.portee());

        // Act
        ResultatEchangeVue resultat = gestionnaire.traiter(new TesterConnecteurCommande(locataire, fournisseur));

        // Assert
        assertThat(List.of(resultat.type(), resultat.resultat(), essai.strategie.appels())).containsExactly("TEST", "SUCCES",
                List.of("test"));
    }

    @Test
    void doitRapporterLEchecDUnEssai() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        essai.strategie.echouer(Optional.of(EchangeEchoue.REFUS_FOURNISSEUR));
        TesterConnecteurGestionnaire gestionnaire = new TesterConnecteurGestionnaire(essai.memoire, essai.disponibles, essai.suivi(),
                essai.portee());

        // Act
        ResultatEchangeVue resultat = gestionnaire.traiter(new TesterConnecteurCommande(locataire, fournisseur));

        // Assert
        assertThat(List.of(resultat.resultat(), resultat.code())).containsExactly("ECHEC", Optional.of(EchangeEchoue.REFUS_FOURNISSEUR));
    }

    @Test
    void doitRefuserDEssayerSansConnecteur() {
        // Arrange
        TesterConnecteurGestionnaire gestionnaire = new TesterConnecteurGestionnaire(essai.memoire, essai.disponibles, essai.suivi(),
                essai.portee());
        TesterConnecteurCommande commande = new TesterConnecteurCommande(locataire, fournisseur);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitProgrammerUnSeulEnvoiParBon() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        UUID commande = UUID.randomUUID();
        boolean premier = programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Act
        boolean second = programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Assert
        assertThat(List.of(premier, second)).containsExactly(true, false);
    }

    @Test
    void doitNeRienProgrammerSansConnecteurQuiEnvoieLesBons() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);

        // Act
        boolean programme = programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(UUID.randomUUID())));

        // Assert
        assertThat(programme).isFalse();
    }

    @Test
    void doitEnvoyerLesBonsDusEtLesAccuser() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon envoi = programme();

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(List.of(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi().etat(), essai.strategie.appels(),
                essai.memoire.journal().getFirst().resume().reference())).containsExactly(EtatEnvoi.ENVOYE,
                List.of("bon " + EchangesFabrique.NUMERO_COMMANDE), Optional.of(EchangesFabrique.NUMERO_COMMANDE));
    }

    @Test
    void doitReprendrePlusTardUnEnvoiEchoue() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon envoi = programme();
        essai.strategie.echouer(Optional.of(EchangeEchoue.RESEAU));

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi()).extracting(EnvoiBon.Suivi::etat,
                EnvoiBon.Suivi::essais, EnvoiBon.Suivi::prochainEssai).containsExactly(EtatEnvoi.EN_ATTENTE, 1,
                Optional.of(EchangesFabrique.LE.plus(PolitiqueResilience.PAR_DEFAUT.premierDelai())));
    }

    @Test
    void doitDiffererSansLeCompterUnEnvoiQuandLeDisjoncteurEstOuvert() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon envoi = programme();
        essai.memoire.noterSante(locataire, fournisseur, new SanteConnecteur(Optional.empty(), Optional.empty(), 3,
                Optional.of(EchangesFabrique.LE.plusSeconds(60)), Optional.empty()));

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi()).extracting(EnvoiBon.Suivi::essais,
                EnvoiBon.Suivi::prochainEssai).containsExactly(0,
                Optional.of(EchangesFabrique.LE.plus(PolitiqueResilience.PAR_DEFAUT.pauseDisjoncteur())));
    }

    @Test
    void doitCompterUnEchecQuandLeConnecteurNEnvoiePlusLesBons() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon envoi = programme();
        essai.memoire.enregistrer(Connecteur.regler(locataire, fournisseur,
                new Connecteur.Reglage(EchangesFabrique.parametres("rest-json", Set.of(Capacite.PRIX)), EchangesFabrique.hotes()),
                EchangesFabrique.modification(1)), new VersionAgregat(1));

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi().dernierCode()).contains(CapaciteNonOfferte.CODE);
    }

    @Test
    void doitTirerLesPrixPlanifiesParLeCompteDeService() {
        // Arrange
        Connecteur.Parametres parametres = new Connecteur.Parametres(new CodeProtocole("rest-json"), Optional.of(new AdresseConnecteur(EchangesFabrique.ADRESSE)), Optional.empty(), Set.of(Capacite.PRIX),
                new FrequenceTirage(12), true);
        essai.memoire.enregistrer(Connecteur.regler(locataire, fournisseur, new Connecteur.Reglage(parametres, EchangesFabrique.hotes()),
                EchangesFabrique.modification(0)), VersionAgregat.INITIALE);

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.recues()).singleElement().extracting(recue -> recue.auteur())
                .isEqualTo(ServirEchangesDusGestionnaire.COMPTE_DE_SERVICE);
    }

    @Test
    void doitRelancerUnEnvoiAbandonne() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.echoue(EchangesFabrique.envoi(locataire, fournisseur, UUID.randomUUID()),
                PolitiqueResilience.PAR_DEFAUT.essaisMaximum());
        essai.memoire.programmer(envoi);
        RelancerEnvoiGestionnaire gestionnaire = new RelancerEnvoiGestionnaire(essai.memoire, essai.portee(), essai.horloge);

        // Act
        gestionnaire.traiter(new RelancerEnvoiCommande(locataire, envoi.id()));

        // Assert
        assertThat(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi().etat()).isEqualTo(EtatEnvoi.EN_ATTENTE);
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiEnAttente() {
        // Arrange
        EnvoiBon envoi = EchangesFabrique.envoi(locataire, fournisseur, UUID.randomUUID());
        essai.memoire.programmer(envoi);
        RelancerEnvoiGestionnaire gestionnaire = new RelancerEnvoiGestionnaire(essai.memoire, essai.portee(), essai.horloge);

        // Act & Assert
        assertThatExceptionOfType(ConflitMetier.class).isThrownBy(() -> gestionnaire.traiter(new RelancerEnvoiCommande(locataire,
                envoi.id())));
    }

    @Test
    void doitProgrammerSeparementLeBonDOrigineEtSonAvenant() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        UUID commande = UUID.randomUUID();
        programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Act
        boolean avenant = programmer().traiter(new ProgrammerEnvoiBonCommande(locataire, avenant(commande, 1)));

        // Assert
        assertThat(avenant).isTrue();
        assertThat(essai.memoire.charger(locataire, new ReferenceBon(commande, 1)).orElseThrow().destination().cleIdempotence())
                .isEqualTo(EchangesFabrique.NUMERO_COMMANDE + "-A1");
    }

    @Test
    void doitReprendreLEnvoiAbandonneDuBon() {
        // Arrange
        UUID commande = UUID.randomUUID();
        EnvoiBon envoi = EchangesFabrique.echoue(EchangesFabrique.envoi(locataire, fournisseur, commande),
                PolitiqueResilience.PAR_DEFAUT.essaisMaximum());
        essai.memoire.programmer(envoi);

        // Act
        boolean repris = reprendre().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Assert
        assertThat(repris).isTrue();
        assertThat(essai.memoire.charger(locataire, envoi.id()).orElseThrow().suivi().etat()).isEqualTo(EtatEnvoi.EN_ATTENTE);
    }

    @Test
    void doitRetirerLesEnvoisSansAccuseDesBonsRemplacesParUnAvenant() {
        // Arrange
        UUID commande = UUID.randomUUID();
        EnvoiBon accuse = EchangesFabrique.envoi(locataire, fournisseur, commande).reussir(EchangesFabrique.LE);
        essai.memoire.programmer(accuse);
        essai.memoire.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande, 1));
        essai.memoire.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande, 2));

        // Act
        int retires = new RetirerEnvoisBonGestionnaire(essai.memoire).traiter(new RetirerEnvoisBonCommande(locataire,
                new BonsDepassesVue(commande, 2)));

        // Assert
        assertThat(retires).isOne();
        assertThat(List.of(0, 1, 2)).extracting(numero -> essai.memoire.charger(locataire, new ReferenceBon(commande, numero))
                .orElseThrow().suivi().etat()).containsExactly(EtatEnvoi.ENVOYE, EtatEnvoi.RETIRE, EtatEnvoi.EN_ATTENTE);
    }

    @Test
    void doitRetirerTousLesEnvoisDUneCommandeAnnulee() {
        // Arrange
        UUID commande = UUID.randomUUID();
        essai.memoire.programmer(EchangesFabrique.echoue(EchangesFabrique.envoi(locataire, fournisseur, commande),
                PolitiqueResilience.PAR_DEFAUT.essaisMaximum()));

        // Act
        int retires = new RetirerEnvoisBonGestionnaire(essai.memoire).traiter(new RetirerEnvoisBonCommande(locataire,
                new BonsDepassesVue(commande, EnvoisBons.TOUS)));

        // Assert
        assertThat(retires).isOne();
        assertThat(essai.memoire.charger(locataire, new ReferenceBon(commande, 0)).orElseThrow().suivi().etat())
                .isEqualTo(EtatEnvoi.RETIRE);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, EnvoisBons.TOUS + 1})
    void doitRefuserUnRetraitHorsBornes(int jusqua) {
        // Arrange
        UUID commande = UUID.randomUUID();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new BonsDepassesVue(commande, jusqua));
    }

    @Test
    void doitProgrammerALaRepriseUnBonJamaisProgramme() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        UUID commande = UUID.randomUUID();

        // Act
        boolean repris = reprendre().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Assert
        assertThat(repris).isTrue();
        assertThat(essai.memoire.charger(locataire, new ReferenceBon(commande, 0))).isPresent();
    }

    @Test
    void doitLaisserALaRepriseUnEnvoiEnAttente() {
        // Arrange
        UUID commande = UUID.randomUUID();
        essai.memoire.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande));

        // Act
        boolean repris = reprendre().traiter(new ProgrammerEnvoiBonCommande(locataire, bon(commande)));

        // Assert
        assertThat(repris).isFalse();
    }

    @Test
    void doitAnnoncerLAccuseDUnBonEnvoye() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon envoi = programme();

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.publies).containsExactly(new EnvoiBonAccuse(locataire, envoi.destination().commande(), 0));
    }

    @Test
    void doitAnnoncerLAbandonDUnBonAuDernierEssai() {
        // Arrange
        connecte("rest-json", Capacite.BONS);
        EnvoiBon presque = EchangesFabrique.echoue(EchangesFabrique.envoi(locataire, fournisseur, UUID.randomUUID()),
                PolitiqueResilience.PAR_DEFAUT.essaisMaximum() - 1);
        essai.memoire.programmer(presque);
        essai.horloge.avancer(Duration.ofDays(1));
        essai.strategie.echouer(Optional.of(EchangeEchoue.RESEAU));

        // Act
        servir().traiter(new ServirEchangesDusCommande(locataire));

        // Assert
        assertThat(essai.publies).containsExactly(new EnvoiBonAbandonne(locataire, presque.destination().commande(), 0));
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiInconnu() {
        // Arrange
        RelancerEnvoiGestionnaire gestionnaire = new RelancerEnvoiGestionnaire(essai.memoire, essai.portee(), essai.horloge);
        RelancerEnvoiCommande commande = new RelancerEnvoiCommande(locataire, new EnvoiBonId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(EnvoiIntrouvable.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitResumerUnEchangeSansContenuNiSecret() {
        // Arrange
        connecte("rest-json", Capacite.PRIX);

        // Act
        tirer().traiter(new TirerListePrixCommande(locataire, fournisseur, EchangesFabrique.AUTEUR));

        // Assert
        assertThat(essai.memoire.journal()).singleElement().extracting(Echange::resume)
                .isEqualTo(new Echange.Resume(2, 0, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitTenirUneSaisieSansCapaciteCommeVide() {
        // Act
        ReglerConnecteurCommande.Saisie saisie = new ReglerConnecteurCommande.Saisie(Optional.of("demonstration"), Optional.empty(),
                Optional.empty(), null, Optional.empty(), true);

        // Assert
        assertThat(saisie.capacites()).isEmpty();
    }

    @Test
    void doitTenirUneListeDHotesAbsenteCommeVide() {
        // Act
        DefinirHotesAutorisesCommande commande = new DefinirHotesAutorisesCommande(locataire, null, VersionAgregat.INITIALE,
                EchangesFabrique.AUTEUR);

        // Assert
        assertThat(commande.hotes()).isEmpty();
    }

    @Test
    void doitCompterUneDureeNulleSiLHorlogeRecule() {
        // Arrange
        Connecteur connecteur = connecte("rest-json", Capacite.PRIX);
        SuiviEchanges.Appel<String> appel = new SuiviEchanges.Appel<>(TypeEchange.TEST, () -> {
            essai.horloge.avancer(Duration.ofSeconds(-5));
            return "fait";
        }, fait -> new Echange.Resume(0, 0, Optional.empty(), Optional.empty()));

        // Act
        essai.suivi().executer(connecteur, appel);

        // Assert
        assertThat(essai.memoire.journal().getFirst().nature().duree()).isZero();
    }
}
