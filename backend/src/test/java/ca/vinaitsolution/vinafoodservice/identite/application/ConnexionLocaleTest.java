package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirMotDePasseCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirParametresConnexionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemanderReinitialisationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirCompteLocalCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresConnexionLocaleRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LirePolitiqueMotDePasseRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresConnexionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ReglesMotDePasseVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionLocaleInactive;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.LienReinitialisationInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.LimiteDebitComptee;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RenouvelerSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.identite.application.ConnexionLocaleBanc.BON;
import static ca.vinaitsolution.vinafoodservice.identite.application.ConnexionLocaleBanc.ORGANISATION;
import static ca.vinaitsolution.vinafoodservice.identite.application.ConnexionLocaleBanc.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Gestionnaires de la connexion locale (VM-02) : CA-1 à CA-8, sur doublures. */
class ConnexionLocaleTest {

    private static final String NOUVEAU = "Nouveau-2026";

    private final ConnexionLocaleBanc banc = new ConnexionLocaleBanc();

    private OuvrirSessionLocaleCommande connexion(String organisation, String sujet, String motDePasse) {
        return new OuvrirSessionLocaleCommande(new CodeOrganisation(organisation), banc.sujet(sujet), new MotDePasse(motDePasse),
                ConnexionLocaleBanc.ORIGINE);
    }

    private DefinirMotDePasseCommande definition(String jeton, String motDePasse) {
        return new DefinirMotDePasseCommande(ORGANISATION, new JetonReinitialisation(jeton), new MotDePasse(motDePasse));
    }

    private void demanderLien(String sujet) {
        banc.demande().traiter(new DemanderReinitialisationCommande(ORGANISATION, banc.sujet(sujet)));
    }

    private void echouer(int fois) {
        OuvrirSessionLocaleCommande mauvaise = connexion("camp-nord", "jtremblay", "Mauvais-1");
        java.util.stream.IntStream.range(0, fois).forEach(rang -> catchThrowable(() -> banc.ouvrir(mauvaise)));
    }

    @Test
    void doitOuvrirUneSessionAvecLeBonMotDePasse() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        SessionLocaleVue session = banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(session.jeton()).isEqualTo(TENANT.valeur() + "/locale/jtremblay/1");
        assertThat(session.toString()).doesNotContain(session.jeton());
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"inconnue, jtremblay", "camp-nord, inconnu"})
    void doitRefuserSansRienReveleretAvecUneVerificationFactice(String organisation, String sujet) {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion(organisation, sujet, BON)));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.hachage.factices()).isEqualTo(1);
    }

    @Test
    void doitVerifierDansUneUniteDeTravailAvecLeCompteVerrouille() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(banc.unite.executions).isEqualTo(1);
    }

    @Test
    void doitRefuserUnCompteSansMotDePasseAvecUneVerificationFactice() {
        // Arrange
        banc.activer();
        Utilisateur utilisateur = banc.inscrire("msavard");
        banc.locale.enregistrer(ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal.ouvrir(utilisateur,
                new CourrielCompte("m@exemple.qc.ca")));

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion("camp-nord", "msavard", BON)));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.hachage.factices()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnMauvaisMotDePasseSansVerificationFactice() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion("camp-nord", "jtremblay", "Mauvais-1")));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.hachage.factices()).isZero();
    }

    @Test
    void doitVerrouillerAuTroisiemeEchecMemeAvecLeBonMotDePasse() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        echouer(3);

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion("camp-nord", "jtremblay", BON)));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.locale.charger(TENANT, utilisateur.id()).orElseThrow().estEnAttente(banc.horloge.maintenant())).isTrue();
    }

    @Test
    void doitRouvrirLaConnexionALaFinDuVerrouillage() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        echouer(3);
        banc.horloge.avancer(Duration.ofMinutes(15));

        // Act
        SessionLocaleVue session = banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(session.jeton()).endsWith("/jtremblay/1");
    }

    @Test
    void doitEnvoyerUnLienAUnCompteLocalActif() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");

        // Act
        demanderLien("jtremblay");

        // Assert
        assertThat(banc.envois).containsExactly("jtremblay@exemple.qc.ca|camp-nord|" + banc.jetonNumero(1) + "|15");
        assertThat(banc.locale.duCompte(TENANT, utilisateur.id())).get()
                .satisfies(lien -> assertThat(lien.empreinte()).isEqualTo(banc.empreinteDuJeton(1)));
    }

    @Test
    void doitIgnorerEnSilenceUneDemandeTropRapprochee() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");

        // Act
        demanderLien("jtremblay");

        // Assert
        assertThat(banc.envois).hasSize(1);
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"inconnue, jtremblay", "camp-nord, inconnu"})
    void doitIgnorerEnSilenceUneDemandeSansCompte(String organisation, String sujet) {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        banc.demande().traiter(new DemanderReinitialisationCommande(new CodeOrganisation(organisation), banc.sujet(sujet)));

        // Assert
        assertThat(banc.envois).isEmpty();
    }

    @Test
    void doitEnvoyerUnNouveauLienUneMinuteApres() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.horloge.avancer(Duration.ofMinutes(1));

        // Act
        demanderLien("jtremblay");

        // Assert
        assertThat(banc.envois).hasSize(2);
    }

    @Test
    void doitDefinirLeMotDePasseEtAvancerLaGeneration() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");

        // Act
        banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id()).orElseThrow().etat().generation()).isEqualTo(2);
        assertThat(banc.ouvrir(connexion("camp-nord", "jtremblay", NOUVEAU)).jeton()).endsWith("/jtremblay/2");
    }

    @Test
    void doitRefuserDeReutiliserUnLien() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU));

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), "Encore-2026")));
    }

    @Test
    void doitRefuserUnMotDePasseFaibleSansBrulerLeLien() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        Throwable faible = catchThrowable(() -> banc.definition().traiter(definition(banc.jetonNumero(1), "faible")));

        // Act
        banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU));

        // Assert
        assertThat(faible).isInstanceOf(ValidationEchouee.class);
        assertThat(banc.ouvrir(connexion("camp-nord", "jtremblay", NOUVEAU)).jeton()).endsWith("/2");
    }

    @Test
    void doitRefuserUnLienExpire() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.horloge.avancer(Duration.ofMinutes(15));

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU)));
    }

    @Test
    void doitRefuserUnLienInconnu() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(9), NOUVEAU)));
    }

    @Test
    void doitRefuserLeLienPresenteAUneAutreOrganisation() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        DefinirMotDePasseCommande ailleurs = new DefinirMotDePasseCommande(new CodeOrganisation("autre"),
                new JetonReinitialisation(banc.jetonNumero(1)), new MotDePasse(NOUVEAU));

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class).isThrownBy(() -> banc.definition().traiter(ailleurs));
    }

    @Test
    void doitRefuserLeLienQuandLaConnexionLocaleAEteDesactivee() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.locale.enregistrer(ParametresConnexionLocale.parDefaut(TENANT));

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU)));
    }

    @Test
    void doitRefuserLeLienDUnUtilisateurDesactive() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        utilisateur.desactiver();
        banc.identite.mettreAJour(utilisateur);

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU)));
    }

    @Test
    void doitRefuserUnLienConsommeEntreTempsParUneAutreRequete() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.locale.consommer(banc.locale.duCompte(TENANT, utilisateur.id()).orElseThrow());

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU)));
    }

    @Test
    void doitRefuserUnLienConsommeParUneAutreRequetePendantLeHachage() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");
        banc.pendantLeHachage = () -> banc.locale.consommer(banc.locale.duCompte(TENANT, utilisateur.id()).orElseThrow());

        // Act & Assert
        assertThatExceptionOfType(LienReinitialisationInvalide.class)
                .isThrownBy(() -> banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU)));
    }

    @Test
    void doitOuvrirLeCompteLocalEtEnvoyerUnLienDeDefinition() {
        // Arrange
        banc.activer();
        Utilisateur utilisateur = banc.inscrire("msavard");

        // Act
        banc.ouvertureCompte().traiter(new OuvrirCompteLocalCommande(TENANT, utilisateur.id(), new CourrielCompte("m@exemple.qc.ca")));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id())).get()
                .satisfies(compte -> assertThat(compte.etat().empreinte()).isEmpty());
        assertThat(banc.envois).containsExactly("m@exemple.qc.ca|camp-nord|" + banc.jetonNumero(1) + "|15");
    }

    @Test
    void doitRouvrirUnCompteExistantSansToucherAuMotDePasse() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");

        // Act
        banc.ouvertureCompte().traiter(new OuvrirCompteLocalCommande(TENANT, utilisateur.id(), new CourrielCompte("neuf@exemple.qc.ca")));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id())).get().satisfies(compte -> {
            assertThat(compte.courriel()).isEqualTo(new CourrielCompte("neuf@exemple.qc.ca"));
            assertThat(compte.etat().empreinte()).isPresent();
        });
    }

    @Test
    void doitRefuserDOuvrirUnCompteSansConnexionLocale() {
        // Arrange
        Utilisateur utilisateur = banc.inscrire("msavard");
        OuvrirCompteLocalCommande commande = new OuvrirCompteLocalCommande(TENANT, utilisateur.id(), new CourrielCompte("m@exemple.qc.ca"));

        // Act & Assert
        assertThatExceptionOfType(ConnexionLocaleInactive.class).isThrownBy(() -> banc.ouvertureCompte().traiter(commande));
    }

    @Test
    void doitRefuserDOuvrirLeCompteDUnUtilisateurInconnu() {
        // Arrange
        banc.activer();
        OuvrirCompteLocalCommande commande = new OuvrirCompteLocalCommande(TENANT, new UtilisateurId(UUID.randomUUID()),
                new CourrielCompte("m@exemple.qc.ca"));

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> banc.ouvertureCompte().traiter(commande));
    }

    @Test
    void doitDefinirPuisRelireLesParametres() {
        // Arrange
        banc.parametres().traiter(new DefinirParametresConnexionLocaleCommande(TENANT, true, 4, 20, 10, 12));

        // Act
        Optional<ParametresConnexionLocaleVue> vue = banc.lectureParametres().traiter(new LireParametresConnexionLocaleRequete(TENANT));

        // Assert
        assertThat(vue).contains(new ParametresConnexionLocaleVue(true, 4, 20, 10, 12));
    }

    @Test
    void doitRendreLesParametresParDefautDUnTenantSansReglage() {
        // Act
        Optional<ParametresConnexionLocaleVue> vue = banc.lectureParametres()
                .traiter(new LireParametresConnexionLocaleRequete(new LocataireId(UUID.randomUUID())));

        // Assert
        assertThat(vue).contains(new ParametresConnexionLocaleVue(false, 5, 15, 15, 8));
    }

    @Test
    void doitAnnoncerLaLongueurMinimaleDuTenant() {
        // Arrange
        banc.parametres().traiter(new DefinirParametresConnexionLocaleCommande(TENANT, true, 4, 20, 10, 12));

        // Act
        Optional<ReglesMotDePasseVue> politique = banc.politique().traiter(new LirePolitiqueMotDePasseRequete(ORGANISATION));

        // Assert
        assertThat(politique).contains(new ReglesMotDePasseVue(12));
    }

    @Test
    void doitAnnoncerLaLongueurParDefautPourUneOrganisationInconnue() {
        // Act
        Optional<ReglesMotDePasseVue> politique = banc.politique()
                .traiter(new LirePolitiqueMotDePasseRequete(new CodeOrganisation("inconnue")));

        // Assert
        assertThat(politique).contains(new ReglesMotDePasseVue(8));
    }

    @Test
    void doitFaireExpirerLaSessionAuBoutDuDelaiDInactiviteDuTenant() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        banc.sessions.enregistrer(new ParametresSession(TENANT, new DelaiInactivite(45)));

        // Act
        SessionLocaleVue session = banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(session.expireLe()).isEqualTo(banc.horloge.maintenant().plus(Duration.ofMinutes(45)));
    }

    @Test
    void doitPermettreLeBonMotDePasseUneSecondeApresLeTroisiemeEchec() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        echouer(3);
        banc.horloge.avancer(Duration.ofSeconds(1));

        // Act
        SessionLocaleVue session = banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(session.jeton()).endsWith("/jtremblay/1");
    }

    @Test
    void doitRenouvelerUneSessionLocaleEnVigueur() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        SessionLocaleVue session = banc.renouvellement().traiter(new RenouvelerSessionLocaleCommande(TENANT, banc.sujet("jtremblay"),
                banc.horloge.maintenant(), MethodeAuthentification.LOCALE, false,
                ConnexionLocaleBanc.ORIGINE));

        // Assert
        assertThat(session.jeton()).isEqualTo(TENANT.valeur() + "/locale/jtremblay/1");
        assertThat(session.expireLe()).isEqualTo(banc.horloge.maintenant().plus(Duration.ofMinutes(30)));
    }

    @Test
    void doitRefuserDeRenouvelerQuandLaConnexionLocaleEstCoupee() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        banc.locale.enregistrer(ParametresConnexionLocale.parDefaut(TENANT));
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, banc.sujet("jtremblay"),
                banc.horloge.maintenant(), MethodeAuthentification.LOCALE, false,
                ConnexionLocaleBanc.ORIGINE);

        // Act & Assert
        assertThatExceptionOfType(ConnexionRefusee.class).isThrownBy(() -> banc.renouvellement().traiter(commande));
    }

    @Test
    void doitFermerToutesLesSessionsLocalesALaDeconnexion() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");

        // Act
        banc.fermeture().traiter(new SessionLocaleCommande(TENANT, banc.sujet("jtremblay"), MethodeAuthentification.LOCALE));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id()).orElseThrow().etat().generation()).isEqualTo(2);
        assertThat(banc.unite.executions).isEqualTo(1);
    }

    @Test
    void doitIgnorerLaDeconnexionDUneSessionSansCompteLocal() {
        // Arrange
        Utilisateur utilisateur = banc.inscrire("oidc-seulement");

        // Act
        banc.fermeture().traiter(new SessionLocaleCommande(TENANT, banc.sujet("oidc-seulement"), MethodeAuthentification.LOCALE));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id())).isEmpty();
    }

    @Test
    void doitNeRienEnvoyerAuDelaDuQuotaDeLiensDuCompte() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        banc.epuisees.add(new CleDebit(CleDebit.Portee.LIENS_DU_COMPTE, TENANT.valeur() + "/" + utilisateur.id().valeur()));

        // Act
        demanderLien("jtremblay");

        // Assert
        assertThat(banc.envois).isEmpty();
    }

    @Test
    void doitTerminerNormalementUneDemandeMemeEnPanne() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        banc.estEnvoiEnPanne = true;

        // Act
        Throwable issue = catchThrowable(() -> demanderLien("jtremblay"));

        // Assert
        assertThat(issue).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"ORIGINE_IDENTIFIANT, 203.0.113.7/jtremblay", "ORIGINE, 203.0.113.7", "ORGANISATION, camp-nord"})
    void doitRefuserAuDelaDuQuotaDuCoupleDeLOrigineOuDeLOrganisation(CleDebit.Portee portee, String valeur) {
        // Arrange
        banc.epuisees.add(new CleDebit(portee, valeur));
        ControlerDebitCommande commande = new ControlerDebitCommande("203.0.113.7", ORGANISATION, Optional.of(banc.sujet("jtremblay")));

        // Act & Assert
        assertThatExceptionOfType(DebitDepasse.class).isThrownBy(() -> banc.debit().traiter(commande))
                .satisfies(refus -> assertThat(refus.secondesAvantReprise()).isEqualTo(30));
    }

    @Test
    void doitLaisserUnCollegueDuMemeEtablissementSeConnecterQuandUnePersonneSAcharne() {
        // Arrange
        banc.epuisees.add(new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, "203.0.113.7/jtremblay"));
        ControlerDebitCommande collegue = new ControlerDebitCommande("203.0.113.7", ORGANISATION, Optional.of(banc.sujet("msavard")));

        // Act
        Throwable issue = catchThrowable(() -> banc.debit().traiter(collegue));

        // Assert
        assertThat(issue).isNull();
    }

    @Test
    void doitBornerParOrigineUnePulverisationDIdentifiantsVaries() {
        // Arrange
        LimiteDebitComptee limite = new LimiteDebitComptee(300);
        ControlerDebitGestionnaire debit = new ControlerDebitGestionnaire(limite);
        IntStream.range(0, 300).forEach(rang -> debit.traiter(new ControlerDebitCommande("203.0.113.7",
                new CodeOrganisation("org-" + rang), Optional.of(banc.sujet("pulverise-" + rang)))));
        ControlerDebitCommande suivante = new ControlerDebitCommande("203.0.113.7", new CodeOrganisation("org-neuve"),
                Optional.of(banc.sujet("pulverise-neuf")));

        // Act & Assert
        assertThatExceptionOfType(DebitDepasse.class).isThrownBy(() -> debit.traiter(suivante));
    }

    @Test
    void doitCompterParOrigineUneDemandeSansIdentifiant() {
        // Arrange
        banc.epuisees.add(new CleDebit(CleDebit.Portee.ORIGINE, "203.0.113.7"));
        ControlerDebitCommande commande = new ControlerDebitCommande("203.0.113.7", ORGANISATION, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(DebitDepasse.class).isThrownBy(() -> banc.debit().traiter(commande));
    }

    @Test
    void doitVerifierLeMotDePasseHorsDeLUniteDeTravail() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");

        // Act
        banc.ouvrir(connexion("camp-nord", "jtremblay", BON));

        // Assert
        assertThat(banc.calculsSousVerrou).isZero();
        assertThat(banc.unite.executions).isEqualTo(1);
    }

    @Test
    void doitHacherLeNouveauMotDePasseHorsDeLUniteDeTravail() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        demanderLien("jtremblay");

        // Act
        banc.definition().traiter(definition(banc.jetonNumero(1), NOUVEAU));

        // Assert
        assertThat(banc.calculsSousVerrou).isZero();
    }

    @Test
    void doitNePasCompterUnEchecSiLeMotDePasseAChangeEntreLaVerificationEtLeVerrou() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        banc.pendantLaVerification = () -> banc.redefinirLeMotDePasse(utilisateur, "Concurrent-2026");

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion("camp-nord", "jtremblay", "Mauvais-1")));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.locale.charger(TENANT, utilisateur.id()).orElseThrow().etat().echecs()).isZero();
    }

    @Test
    void doitRefuserLeBonMotDePasseSiLeCompteEstRedefiniPendantLaVerification() {
        // Arrange
        Utilisateur utilisateur = banc.compteAvecMotDePasse("jtremblay");
        banc.pendantLaVerification = () -> banc.redefinirLeMotDePasse(utilisateur, "Concurrent-2026");

        // Act
        Throwable refus = catchThrowable(() -> banc.ouvrir(connexion("camp-nord", "jtremblay", BON)));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.sessionsEmises()).isZero();
    }

    @Test
    void doitBornerLeRenouvellementParLaDureeAbsolueDuTenant() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        banc.sessions.enregistrer(new ParametresSession(TENANT, new DelaiInactivite(30), Optional.of(new DureeAbsolueSession(60))));
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, banc.sujet("jtremblay"),
                banc.horloge.maintenant().minus(Duration.ofMinutes(50)), MethodeAuthentification.LOCALE, false,
                ConnexionLocaleBanc.ORIGINE);

        // Act
        SessionLocaleVue session = banc.renouvellement().traiter(commande);

        // Assert
        assertThat(session.expireLe()).isEqualTo(banc.horloge.maintenant().plus(Duration.ofMinutes(10)));
    }

    @Test
    void doitRefuserLeRenouvellementAuDelaDeLaDureeAbsolueDuTenant() {
        // Arrange
        banc.compteAvecMotDePasse("jtremblay");
        banc.sessions.enregistrer(new ParametresSession(TENANT, new DelaiInactivite(30), Optional.of(new DureeAbsolueSession(60))));
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, banc.sujet("jtremblay"),
                banc.horloge.maintenant().minus(Duration.ofMinutes(60)), MethodeAuthentification.LOCALE, false,
                ConnexionLocaleBanc.ORIGINE);

        // Act & Assert
        assertThatExceptionOfType(ConnexionRefusee.class).isThrownBy(() -> banc.renouvellement().traiter(commande));
    }
}
