package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RenouvelerSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.VerifierSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ModesConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeSecondFacteurInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.DefiInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.GenerateurJetonReinitialisationFactice;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.BON;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.EXTERNE;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.INTERNE;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.ORGANISATION;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** VM-06 (EF-30, EF-31, EF-33) : connexion par l'annuaire, rôles par groupe, second facteur hors réseau, sur doublures. */
class ConnexionAnnuaireTest {

    private final AnnuaireBanc banc = new AnnuaireBanc();

    private IssueConnexionVue ouvrir(String identifiant, String motDePasse, java.util.Optional<
            ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau> origine) {
        return banc.ouverture().traiter(banc.connexion(identifiant, motDePasse, origine));
    }

    @Test
    void doitOuvrirUneSessionDepuisLeReseauInterneAvecLesRolesDesGroupes() {
        // Arrange
        Role role = banc.annuaireActifAvecCuisinier("jtremblay");

        // Act
        IssueConnexionVue issue = ouvrir("jtremblay", BON, INTERNE);

        // Assert
        assertThat(issue.session().orElseThrow().jeton()).isEqualTo(TENANT.valeur() + "/annuaire/jtremblay/0");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        assertThat(banc.annuaire.rolesAnnuaire(TENANT, utilisateur.id())).containsExactly(role.id());
        assertThat(banc.comptes.charger(TENANT, utilisateur.id()).orElseThrow().etat().derniereConnexionLe())
                .contains(banc.horloge.maintenant());
        assertThat(banc.comptes.natures()).containsExactly(EvenementAcces.Nature.CONNEXION_REUSSIE);
    }

    @Test
    void doitRetirerLeRoleALaConnexionSuivanteQuandLeGroupeEstRetire() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        ouvrir("jtremblay", BON, INTERNE);
        banc.ad.changerGroupes("jtremblay", AnnuaireBanc.GROUPE_PLONGEURS);

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        assertThat(banc.annuaire.rolesAnnuaire(TENANT, utilisateur.id())).isEmpty();
        assertThat(banc.comptes.natures()).containsSubsequence(EvenementAcces.Nature.ROLES_RETIRES_PAR_ANNUAIRE,
                EvenementAcces.Nature.CONNEXION_REFUSEE);
        assertThat(banc.comptes.evenements().get(1).detail()).startsWith("rôles retirés : ");
    }

    @Test
    void doitRefuserSansAucunGroupeCorrespondantSansCompterDEchec() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        banc.ad.changerGroupes("jtremblay");

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        assertThat(banc.comptes.charger(TENANT, utilisateur.id())).isEmpty();
    }

    @Test
    void doitCompterUnMauvaisMotDePasseEtImposerLeDelaiAuDelaDeCinq() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        IntStream.range(0, 4).forEach(rang -> catchThrowable(() -> ouvrir("jtremblay", "Mauvais-1", INTERNE)));

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", "Mauvais-1", INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        Throwable pendantLeDelai = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));
        assertThat(pendantLeDelai).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.ad.liaisons()).isEqualTo(5);
        assertThat(banc.hachage.factices()).isEqualTo(1);
    }

    @Test
    void doitRefuserSansLeCompterLeBonMotDePasseQuandUnEssaiConcurrentImposeLeDelai() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        IntStream.range(0, 4).forEach(rang -> catchThrowable(() -> ouvrir("jtremblay", "Mauvais-1", INTERNE)));
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.ad.pendantLaLiaison(() -> {
            CompteAnnuaire concurrent = banc.comptes.chargerPourModification(TENANT, utilisateur.id()).orElseThrow();
            concurrent.enregistrerEchec(banc.horloge.maintenant());
            banc.comptes.enregistrer(concurrent);
        });

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.comptes.charger(TENANT, utilisateur.id())).get().extracting(compte -> compte.etat().echecs()).isEqualTo(5);
    }

    @Test
    void doitRefuserUnUtilisateurNonInscritSansLiaisonASonNomApresUneSonde() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        banc.ad.inscrire("inconnu", BON, AnnuaireBanc.GROUPE_CUISINIERS);

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("inconnu", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.ad.liaisons()).isZero();
        assertThat(banc.ad.sondes()).isEqualTo(1);
        assertThat(banc.comptes.evenements()).singleElement().satisfies(evenement -> assertThat(evenement.sujet()).isEmpty());
    }

    /** Anti-énumération (ADR 0045) : annuaire en panne, un identifiant inconnu reçoit la même 503 qu'un inscrit, et rien n'est consigné. */
    @Test
    void doitRepondreLaMemePanneAUnIdentifiantInconnuQuAUnInscrit() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        banc.ad.tomberEnPanne();

        // Act
        Throwable inconnu = catchThrowable(() -> ouvrir("personne-inconnue", BON, INTERNE));

        // Assert
        Throwable inscrit = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));
        assertThat(inconnu).isInstanceOf(AnnuaireIndisponible.class);
        assertThat(inscrit).isInstanceOf(AnnuaireIndisponible.class);
        assertThat(banc.comptes.evenements()).isEmpty();
    }

    @Test
    void doitRefuserQuandLAnnuaireEstInactifOuLOrganisationInconnue() {
        // Arrange
        banc.inscrire("jtremblay");
        OuvrirSessionAnnuaireCommande inconnue = new OuvrirSessionAnnuaireCommande(new CodeOrganisation("inconnue"),
                new SujetUtilisateur("jtremblay"), new ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse(BON), INTERNE);

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(ConnexionRefusee.class);
        assertThat(catchThrowable(() -> banc.ouverture().traiter(inconnue))).isInstanceOf(ConnexionRefusee.class);
        assertThat(banc.ad.liaisons()).isZero();
        assertThat(banc.ad.sondes()).isZero();
    }

    @Test
    void doitTransmettreLaPanneDeLAnnuaireSansCompterDEchec() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        banc.ad.tomberEnPanne();

        // Act
        Throwable panne = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(panne).isInstanceOf(AnnuaireIndisponible.class);
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        assertThat(banc.comptes.charger(TENANT, utilisateur.id())).isEmpty();
    }

    @Test
    void doitExigerLEnrolementHorsReseauSansSecondFacteur() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, EXTERNE));

        // Assert
        assertThat(refus).isInstanceOf(EnrolementRequis.class);
        assertThat(banc.comptes.evenements()).singleElement().satisfies(evenement -> {
            assertThat(evenement.nature()).isEqualTo(EvenementAcces.Nature.SECOND_FACTEUR_EXIGE);
            assertThat(evenement.detail()).isEqualTo("non enrôlé");
        });
        assertThat(banc.emetteur.emissions()).isZero();
    }

    @Test
    void doitExigerLeSecondFacteurSansPlageInterneDeclaree() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        banc.annuaire.plages(TENANT).forEach(plage -> banc.annuaire.retirer(TENANT, plage.id()));

        // Act
        Throwable refus = catchThrowable(() -> ouvrir("jtremblay", BON, INTERNE));

        // Assert
        assertThat(refus).isInstanceOf(EnrolementRequis.class);
    }

    @Test
    void doitRemettreUnDefiHorsReseauPuisOuvrirLaSessionApresLeCode() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);

        // Act
        SessionLocaleVue session = banc.verificateur().traiter(banc.verification(issue, banc.codeCourant(utilisateur)));

        // Assert
        assertThat(issue.session()).isEmpty();
        assertThat(issue.defi().orElseThrow().expireLe()).isEqualTo(banc.horloge.maintenant().plus(DefiSecondFacteur.VALIDITE));
        assertThat(issue.defi().orElseThrow().toString()).doesNotContain(issue.defi().orElseThrow().valeur());
        assertThat(session.jeton()).isEqualTo(TENANT.valeur() + "/annuaire+otp/jtremblay/0");
        assertThat(banc.emetteur.derniere()).isEqualTo(new AuthentificationSession(MethodeAuthentification.ANNUAIRE, 0, true));
        assertThat(banc.comptes.natures()).containsExactly(EvenementAcces.Nature.SECOND_FACTEUR_EXIGE,
                EvenementAcces.Nature.SECOND_FACTEUR_REUSSI);
    }

    @Test
    void doitRefuserLeRejeuDuCodeEtLeDefiDejaRelevé() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue premiere = ouvrir("jtremblay", BON, EXTERNE);
        String code = banc.codeCourant(utilisateur);
        banc.verificateur().traiter(banc.verification(premiere, code));
        IssueConnexionVue seconde = ouvrir("jtremblay", BON, EXTERNE);

        // Act
        Throwable rejeu = catchThrowable(() -> banc.verificateur().traiter(banc.verification(seconde, code)));

        // Assert
        assertThat(rejeu).isInstanceOf(CodeSecondFacteurInvalide.class);
        assertThat(catchThrowable(() -> banc.verificateur().traiter(banc.verification(premiere, code)))).isInstanceOf(DefiInvalide.class);
        assertThat(banc.comptes.natures()).contains(EvenementAcces.Nature.SECOND_FACTEUR_REFUSE);
    }

    @Test
    void doitEpuiserPuisRetirerLeDefiApresCinqCodesFaux() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);
        IntStream.range(0, DefiSecondFacteur.ESSAIS_MAXIMUM)
                .forEach(rang -> catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, "999999"))));

        // Act
        Throwable epuise = catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, banc.codeCourant(utilisateur))));

        // Assert
        assertThat(epuise).isInstanceOf(DefiInvalide.class);
        assertThat(banc.facteurs.defisEnCours()).isZero();
    }

    @Test
    void doitRetirerAuRefusUnDefiExpire() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);
        banc.horloge.avancer(DefiSecondFacteur.VALIDITE.plusSeconds(1));

        // Act
        Throwable expire = catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, banc.codeCourant(utilisateur))));

        // Assert
        assertThat(expire).isInstanceOf(DefiInvalide.class);
        assertThat(banc.facteurs.defisEnCours()).isZero();
    }

    @Test
    void doitAccepterUnCodeDeSecoursUneSeuleFois() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        banc.facteurs.remplacerCodesSecours(TENANT, utilisateur.id(), java.util.Set.of(banc.cryptographie.empreinte("AAAAAAAAAAAAAAAB")));
        IssueConnexionVue premiere = ouvrir("jtremblay", BON, EXTERNE);
        banc.verificateur().traiter(banc.verification(premiere, "AAAA-AAAA-AAAA-AAAB"));
        IssueConnexionVue seconde = ouvrir("jtremblay", BON, EXTERNE);

        // Act
        Throwable reutilise = catchThrowable(() -> banc.verificateur().traiter(banc.verification(seconde, "AAAAAAAAAAAAAAAB")));

        // Assert
        assertThat(reutilise).isInstanceOf(CodeSecondFacteurInvalide.class);
        assertThat(banc.facteurs.compterCodesSecours(TENANT, utilisateur.id())).isZero();
    }

    @Test
    void doitRefuserToutCodePendantLeDelaiDuSecondFacteur() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        banc.facteurs.remplacerCodesSecours(TENANT, utilisateur.id(), java.util.Set.of(banc.cryptographie.empreinte("AAAAAAAAAAAAAAAB")));
        IntStream.range(0, 5).forEach(rang -> {
            IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);
            catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, "999999")));
        });
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);

        // Act
        Throwable refus = catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, "AAAAAAAAAAAAAAAB")));

        // Assert
        assertThat(refus).isInstanceOf(CodeSecondFacteurInvalide.class);
        assertThat(banc.facteurs.compterCodesSecours(TENANT, utilisateur.id())).isEqualTo(1);
    }

    @Test
    void doitRefuserUnDefiIllisibleInconnuOuDUneOrganisationInconnue() {
        // Arrange
        VerifierSecondFacteurCommande illisible = new VerifierSecondFacteurCommande(ORGANISATION, "court", new CodeVerification("123456"),
                EXTERNE);
        VerifierSecondFacteurCommande inconnu = new VerifierSecondFacteurCommande(ORGANISATION,
                GenerateurJetonReinitialisationFactice.jetonNumero(42), new CodeVerification("123456"), EXTERNE);
        VerifierSecondFacteurCommande ailleurs = new VerifierSecondFacteurCommande(new CodeOrganisation("autre"),
                GenerateurJetonReinitialisationFactice.jetonNumero(42), new CodeVerification("123456"), EXTERNE);

        // Act
        Throwable refus = catchThrowable(() -> banc.verificateur().traiter(illisible));

        // Assert
        assertThat(refus).isInstanceOf(DefiInvalide.class);
        assertThat(catchThrowable(() -> banc.verificateur().traiter(inconnu))).isInstanceOf(DefiInvalide.class);
        assertThat(catchThrowable(() -> banc.verificateur().traiter(ailleurs))).isInstanceOf(DefiInvalide.class);
        assertThat(illisible.toString()).doesNotContain("court", "123456");
    }

    @Test
    void doitRefuserLeDefiQuandLeSecondFacteurAEteReinitialiseEntreTemps() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);
        banc.facteurs.supprimer(TENANT, utilisateur.id());

        // Act
        Throwable refus = catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, "123456")));

        // Assert
        assertThat(refus).isInstanceOf(DefiInvalide.class);
    }

    @Test
    void doitRefuserLeDefiDUnUtilisateurDesactiveEntreTemps() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();
        banc.secondFacteurActif(utilisateur);
        IssueConnexionVue issue = ouvrir("jtremblay", BON, EXTERNE);
        utilisateur.desactiver();
        banc.identite.mettreAJour(utilisateur);

        // Act
        Throwable refus = catchThrowable(() -> banc.verificateur().traiter(banc.verification(issue, banc.codeCourant(utilisateur))));

        // Assert
        assertThat(refus).isInstanceOf(DefiInvalide.class);
    }

    @Test
    void doitRenouvelerUneSessionDAnnuaireAvecSaMethodeEtSonSecondFacteur() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        ouvrir("jtremblay", BON, INTERNE);
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, new SujetUtilisateur("jtremblay"),
                banc.horloge.maintenant(), MethodeAuthentification.ANNUAIRE, true, EXTERNE);

        // Act
        SessionLocaleVue session = banc.renouvellement().traiter(commande);

        // Assert
        assertThat(session.jeton()).isEqualTo(TENANT.valeur() + "/annuaire+otp/jtremblay/0");
    }

    @Test
    void doitRefuserDeRenouvelerHorsReseauUneSessionOuverteSansSecondFacteur() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        ouvrir("jtremblay", BON, INTERNE);
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, new SujetUtilisateur("jtremblay"),
                banc.horloge.maintenant(), MethodeAuthentification.ANNUAIRE, false, EXTERNE);

        // Act & Assert
        assertThatExceptionOfType(ConnexionRefusee.class).isThrownBy(() -> banc.renouvellement().traiter(commande));
    }

    @Test
    void doitRefuserDeRenouvelerQuandLAnnuaireEstDesactive() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        ouvrir("jtremblay", BON, INTERNE);
        banc.annuaire.enregistrer(ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire.initiaux(TENANT),
                new VersionAgregat(1));
        RenouvelerSessionLocaleCommande commande = new RenouvelerSessionLocaleCommande(TENANT, new SujetUtilisateur("jtremblay"),
                banc.horloge.maintenant(), MethodeAuthentification.ANNUAIRE, false, INTERNE);

        // Act & Assert
        assertThatExceptionOfType(ConnexionRefusee.class).isThrownBy(() -> banc.renouvellement().traiter(commande));
    }

    @Test
    void doitFermerLesSessionsDAnnuaireALaDeconnexion() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");
        ouvrir("jtremblay", BON, INTERNE);
        Utilisateur utilisateur = banc.identite.parSujet(TENANT, new SujetUtilisateur("jtremblay")).orElseThrow();

        // Act
        banc.fermeture().traiter(new SessionLocaleCommande(TENANT, new SujetUtilisateur("jtremblay"), MethodeAuthentification.ANNUAIRE));

        // Assert
        assertThat(banc.comptes.charger(TENANT, utilisateur.id()).orElseThrow().etat().generation()).isEqualTo(1);
        assertThat(banc.comptes.natures()).endsWith(EvenementAcces.Nature.DECONNEXION);
    }

    @Test
    void doitIgnorerLaDeconnexionSansCompteDAnnuaire() {
        // Arrange
        banc.inscrire("jtremblay");

        // Act
        banc.fermeture().traiter(new SessionLocaleCommande(TENANT, new SujetUtilisateur("jtremblay"), MethodeAuthentification.ANNUAIRE));

        // Assert
        assertThat(banc.comptes.evenements()).isEmpty();
    }

    @Test
    void doitAnnoncerLesModesDeConnexionDeLOrganisation() {
        // Arrange
        banc.annuaire.enregistrer(AnnuaireFabrique.actif(TENANT), VersionAgregat.INITIALE);

        // Act
        var modes = banc.modes().traiter(new ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete(ORGANISATION))
                .orElseThrow();

        // Assert
        assertThat(modes.annuaire()).isTrue();
        assertThat(modes.locale()).isFalse();
        assertThat(banc.modes().traiter(new ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete(
                new CodeOrganisation("inconnue"))).orElseThrow().locale()).isTrue();
    }

    @Test
    void doitAnnoncerLaConnexionLocaleSeulePourUnOrganismeSansAucunMode() {
        // Act
        var modes = banc.modes().traiter(new ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete(ORGANISATION))
                .orElseThrow();

        // Assert
        assertThat(modes.locale()).isTrue();
        assertThat(modes.annuaire()).isFalse();
    }

    @Test
    void doitAnnoncerLesDeuxModesQuandLaConnexionLocaleEtLAnnuaireSontActifs() {
        // Arrange
        banc.locale.enregistrer(new ParametresConnexionLocale(TENANT, true, 3, 15, 15, 8));
        banc.annuaire.enregistrer(AnnuaireFabrique.actif(TENANT), VersionAgregat.INITIALE);

        // Act
        Optional<ModesConnexionVue> modes = banc.modes().traiter(new LireModesConnexionRequete(ORGANISATION));

        // Assert
        assertThat(modes).contains(new ModesConnexionVue(true, true));
    }

    @Test
    void doitRefuserUnCodeDeSecoursMalForme() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeVerification("ABC"));
    }

    @Test
    void doitBornerLaSessionDeLAnnuaireParLeDelaiDInactiviteDuTenant() {
        // Arrange
        banc.annuaireActifAvecCuisinier("jtremblay");

        // Act
        SessionLocaleVue session = ouvrir("jtremblay", BON, INTERNE).session().orElseThrow();

        // Assert
        assertThat(session.expireLe()).isEqualTo(banc.horloge.maintenant().plus(Duration.ofMinutes(30)));
        assertThat(Optional.of(session)).isPresent();
    }
}
