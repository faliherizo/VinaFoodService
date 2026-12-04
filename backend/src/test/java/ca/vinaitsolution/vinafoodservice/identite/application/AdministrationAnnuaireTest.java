package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AjouterCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AjouterPlageCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConfigurerAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConfirmerEnrolementCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DemarrerEnrolementCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReinitialiserSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerPlageCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresAnnuaireRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireSecondFacteurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CodesSecoursVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EnrolementVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatSecondFacteurVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeEnrolementInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ReauthentificationRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** VM-06 : enrôlement du second facteur, réinitialisation, administration de l'annuaire, des correspondances et des plages. */
class AdministrationAnnuaireTest {

    private final AnnuaireBanc banc = new AnnuaireBanc();

    private static ConfigurerAnnuaireCommande.Champs champs(String url) {
        return new ConfigurerAnnuaireCommande.Champs(url, AnnuaireFabrique.BASE, "sAMAccountName", AnnuaireFabrique.GROUPES,
                AnnuaireFabrique.SERVICE, AnnuaireFabrique.AUTORITE.certificatPem());
    }

    @Test
    void doitEnrolerPuisActiverLeSecondFacteurAvecDesCodesDeSecours() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");
        EnrolementVue enrolement = banc.demarrage().traiter(new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve()));

        // Act
        CodesSecoursVue codes = banc.confirmation().traiter(new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                new CodeVerification(banc.codeCourant(utilisateur)), AnnuaireBanc.preuve()));

        // Assert
        assertThat(enrolement.uri()).isEqualTo("otpauth://totp/VinaFoodService%3Ajtremblay?secret=AEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA&issuer=VinaFoodService");
        assertThat(enrolement.cle()).isEqualTo("AEAA AAAA AAAA AAAA AAAA AAAA AAAA AAAA");
        assertThat(enrolement.qr()).isNotEmpty();
        assertThat(enrolement.toString()).doesNotContain("AEAA");
        assertThat(codes.codes()).hasSize(10).allMatch(code -> code.matches("[A-Z2-7]{4}(-[A-Z2-7]{4}){3}"));
        assertThat(codes.toString()).isEqualTo("CodesSecoursVue[10 codes]");
        assertThat(banc.facteurs.compterCodesSecours(TENANT, utilisateur.id())).isEqualTo(10);
        assertThat(banc.etat().traiter(new LireSecondFacteurRequete(TENANT, new SujetUtilisateur("jtremblay"))))
                .contains(new EtatSecondFacteurVue(true, 10));
        assertThat(banc.comptes.natures()).containsExactly(EvenementAcces.Nature.SECOND_FACTEUR_ENROLE);
    }

    @Test
    void doitReduireLURIQuandLeSujetEstTresLong() {
        // Arrange
        String sujet = "s".repeat(190);
        banc.enrolable(sujet);

        // Act
        EnrolementVue enrolement = banc.demarrage().traiter(new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur(sujet), AnnuaireBanc.preuve()));

        // Assert
        assertThat(enrolement.uri()).startsWith("otpauth://totp/VinaFoodService?secret=");
    }

    @Test
    void doitLaisserLeSecondFacteurEnAttenteSurUnPremierCodeFaux() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");
        banc.demarrage().traiter(new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve()));
        ConfirmerEnrolementCommande fausse = new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                new CodeVerification("999999"), AnnuaireBanc.preuve());

        // Act
        Throwable refus = catchThrowable(() -> banc.confirmation().traiter(fausse));

        // Assert
        assertThat(refus).isInstanceOf(CodeEnrolementInvalide.class);
        assertThat(banc.facteurs.charger(TENANT, utilisateur.id()).orElseThrow().etat().estActif()).isFalse();
    }

    @Test
    void doitRefuserUnCodeDeSecoursALEnrolement() {
        // Arrange
        banc.enrolable("jtremblay");
        banc.demarrage().traiter(new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve()));
        ConfirmerEnrolementCommande secours = new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                new CodeVerification("AAAAAAAAAAAAAAAA"), AnnuaireBanc.preuve());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.confirmation().traiter(secours));
    }

    @Test
    void doitRefuserLaConfirmationSansEnrolementEnCours() {
        // Arrange
        banc.enrolable("jtremblay");
        ConfirmerEnrolementCommande commande = new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                new CodeVerification("123456"), AnnuaireBanc.preuve());

        // Act & Assert
        assertThatExceptionOfType(EnrolementIntrouvable.class).isThrownBy(() -> banc.confirmation().traiter(commande));
    }

    @Test
    void doitRefuserUnNouvelEnrolementOuUneConfirmationQuandLeSecondFacteurEstActif() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");
        banc.secondFacteurActif(utilisateur);
        DemarrerEnrolementCommande demarrage = new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve());

        // Act
        Throwable refus = catchThrowable(() -> banc.demarrage().traiter(demarrage));

        // Assert
        assertThat(refus).isInstanceOf(SecondFacteurDejaActif.class);
        assertThatExceptionOfType(SecondFacteurDejaActif.class).isThrownBy(() -> banc.confirmation().traiter(
                new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), new CodeVerification("123456"), AnnuaireBanc.preuve())));
    }

    @Test
    void doitRefuserLEnrolementDUnUtilisateurInconnuDesLaReauthentification() {
        // Arrange
        banc.annuaireActifAvecPharmacien("jtremblay");
        DemarrerEnrolementCommande demarrage = new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("fantome"), AnnuaireBanc.preuve());

        // Act
        Throwable refus = catchThrowable(() -> banc.demarrage().traiter(demarrage));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
        assertThatExceptionOfType(ReauthentificationRefusee.class).isThrownBy(() -> banc.confirmation().traiter(
                new ConfirmerEnrolementCommande(TENANT, new SujetUtilisateur("fantome"), new CodeVerification("123456"), AnnuaireBanc.preuve())));
    }

    /** Un jeton {@code pwd} volé et rejoué depuis Internet n'enrôle pas son appareil, même avec le bon mot de passe (ADR 0045). */
    @Test
    void doitRefuserLEnrolementEtSaConfirmationDepuisInternetMemeAvecLeBonMotDePasse() {
        // Arrange
        banc.enrolable("jtremblay");
        DemarrerEnrolementCommande depuisInternet = new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                AnnuaireBanc.preuve(AnnuaireBanc.BON, AnnuaireBanc.EXTERNE));

        // Act
        Throwable refus = catchThrowable(() -> banc.demarrage().traiter(depuisInternet));

        // Assert
        assertThat(refus).isInstanceOf(EnrolementRequis.class);
        assertThatExceptionOfType(EnrolementRequis.class).isThrownBy(() -> banc.confirmation().traiter(new ConfirmerEnrolementCommande(
                TENANT, new SujetUtilisateur("jtremblay"), new CodeVerification("123456"),
                AnnuaireBanc.preuve(AnnuaireBanc.BON, AnnuaireBanc.EXTERNE))));
        assertThat(banc.ad.liaisons()).isZero();
    }

    @Test
    void doitRefuserLEnrolementSurUnMotDePasseRessaisiFauxEtLeJournaliser() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");
        DemarrerEnrolementCommande mauvais = new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"),
                AnnuaireBanc.preuve("Mauvais-2026", AnnuaireBanc.INTERNE));

        // Act
        Throwable refus = catchThrowable(() -> banc.demarrage().traiter(mauvais));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
        assertThat(banc.facteurs.charger(TENANT, utilisateur.id())).isEmpty();
        assertThat(banc.comptes.natures()).containsExactly(EvenementAcces.Nature.REAUTHENTIFICATION_REFUSEE);
        assertThat(AnnuaireBanc.preuve().toString()).doesNotContain(AnnuaireBanc.BON);
    }

    @Test
    void doitDireInactifSansSecondFacteurConfirme() {
        // Arrange
        banc.enrolable("jtremblay");
        banc.demarrage().traiter(new DemarrerEnrolementCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve()));

        // Act
        var etat = banc.etat().traiter(new LireSecondFacteurRequete(TENANT, new SujetUtilisateur("jtremblay")));

        // Assert
        assertThat(etat).contains(new EtatSecondFacteurVue(false, 0));
    }

    @Test
    void doitReinitialiserLeSecondFacteurEtLeJournaliserAvecSonAuteur() {
        // Arrange
        Utilisateur utilisateur = banc.inscrire("jtremblay");
        banc.secondFacteurActif(utilisateur);

        // Act
        banc.reinitialisation().traiter(new ReinitialiserSecondFacteurCommande(TENANT, utilisateur.id(), AnnuaireBanc.administrateur()));

        // Assert
        assertThat(banc.facteurs.charger(TENANT, utilisateur.id())).isEmpty();
        assertThat(banc.comptes.evenements()).singleElement().satisfies(evenement -> {
            assertThat(evenement.nature()).isEqualTo(EvenementAcces.Nature.SECOND_FACTEUR_REINITIALISE);
            assertThat(evenement.detail()).isEqualTo("par admin-acces");
        });
    }

    @Test
    void doitRefuserDeReinitialiserUnSecondFacteurAbsent() {
        // Arrange
        Utilisateur utilisateur = banc.inscrire("jtremblay");
        ReinitialiserSecondFacteurCommande commande = new ReinitialiserSecondFacteurCommande(TENANT, utilisateur.id(),
                AnnuaireBanc.administrateur());

        // Act
        Throwable refus = catchThrowable(() -> banc.reinitialisation().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(SecondFacteurIntrouvable.class);
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> banc.reinitialisation().traiter(
                new ReinitialiserSecondFacteurCommande(TENANT, new UtilisateurId(UUID.randomUUID()), AnnuaireBanc.administrateur())));
    }

    @Test
    void doitConfigurerLAnnuaireSurLaVersionLueEtLeRelireSansSecret() {
        // Arrange
        ConfigurerAnnuaireCommande commande = new ConfigurerAnnuaireCommande(TENANT, true, champs("ldaps://ad.exemple.local"),
                VersionAgregat.INITIALE, AnnuaireBanc.administrateur());

        // Act
        VersionAgregat version = banc.configuration().traiter(commande);

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        ParametresAnnuaireVue vue = banc.lectureParametres().traiter(new LireParametresAnnuaireRequete(TENANT)).orElseThrow();
        assertThat(vue.estActif()).isTrue();
        assertThat(vue.version()).isEqualTo(1);
        assertThat(vue.secretServiceConfigure()).isTrue();
        assertThat(vue.champs().orElseThrow().url()).isEqualTo("ldaps://ad.exemple.local:636");
        assertThat(vue.champs().orElseThrow().attributIdentifiant()).isEqualTo("sAMAccountName");
    }

    @Test
    void doitRendreDesChampsVidesTantQueLAnnuaireNEstPasConfigure() {
        // Arrange
        banc.estSecretFourni = false;

        // Act
        ParametresAnnuaireVue vue = banc.lectureParametres().traiter(new LireParametresAnnuaireRequete(TENANT)).orElseThrow();

        // Assert
        assertThat(vue.champs()).isEmpty();
        assertThat(vue.secretServiceConfigure()).isFalse();
        assertThat(vue.version()).isZero();
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        ConfigurerAnnuaireCommande commande = new ConfigurerAnnuaireCommande(TENANT, true,
                new ConfigurerAnnuaireCommande.Champs("ldap://ad.exemple.local", "x", " ", "y", null, "pas un PEM"), VersionAgregat.INITIALE,
                AnnuaireBanc.administrateur());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.configuration().traiter(commande))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ, ErreurChamp::code).containsExactly(
                        org.assertj.core.groups.Tuple.tuple("url", "identite.annuaire.url-non-chiffree"),
                        org.assertj.core.groups.Tuple.tuple("baseRecherche", "identite.annuaire.dn-invalide"),
                        org.assertj.core.groups.Tuple.tuple("attributIdentifiant", "identite.annuaire.champ-obligatoire"),
                        org.assertj.core.groups.Tuple.tuple("baseGroupes", "identite.annuaire.dn-invalide"),
                        org.assertj.core.groups.Tuple.tuple("compteService", "identite.annuaire.champ-obligatoire"),
                        org.assertj.core.groups.Tuple.tuple("certificatAutorite", "identite.annuaire.certificat-invalide")));
    }

    @Test
    void doitRefuserUneConfigurationSurUneVersionPerimee() {
        // Arrange
        banc.configuration().traiter(new ConfigurerAnnuaireCommande(TENANT, true, champs("ldaps://ad.exemple.local"), VersionAgregat.INITIALE,
                AnnuaireBanc.administrateur()));
        ConfigurerAnnuaireCommande perimee = new ConfigurerAnnuaireCommande(TENANT, false, champs("ldaps://ad.exemple.local"),
                VersionAgregat.INITIALE, AnnuaireBanc.administrateur());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> banc.configuration().traiter(perimee));
    }

    @Test
    void doitAjouterPuisRetirerUneCorrespondance() {
        // Arrange
        Role role = IdentiteFabrique.role(TENANT, "pharm", "pharmacie.lire");
        banc.identite.ajouter(role);
        CorrespondanceGroupeId id = banc.ajoutCorrespondance().traiter(new AjouterCorrespondanceCommande(TENANT,
                AnnuaireBanc.GROUPE_PHARMACIENS, role.id().valeur()));

        // Act
        banc.retraitCorrespondance().traiter(new RetirerCorrespondanceCommande(TENANT, id));

        // Assert
        assertThat(banc.annuaire.correspondances(TENANT)).isEmpty();
        assertThatExceptionOfType(CorrespondanceIntrouvable.class).isThrownBy(() -> banc.retraitCorrespondance()
                .traiter(new RetirerCorrespondanceCommande(TENANT, id)));
    }

    @Test
    void doitRefuserUneCorrespondanceEnDoubleOuVersUnRoleInconnu() {
        // Arrange
        Role role = IdentiteFabrique.role(TENANT, "pharm", "pharmacie.lire");
        banc.identite.ajouter(role);
        AjouterCorrespondanceCommande commande = new AjouterCorrespondanceCommande(TENANT, AnnuaireBanc.GROUPE_PHARMACIENS,
                role.id().valeur());
        banc.ajoutCorrespondance().traiter(commande);

        // Act
        Throwable refus = catchThrowable(() -> banc.ajoutCorrespondance().traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(CorrespondanceExistante.class);
        assertThatExceptionOfType(RoleIntrouvable.class).isThrownBy(() -> banc.ajoutCorrespondance().traiter(
                new AjouterCorrespondanceCommande(TENANT, AnnuaireBanc.GROUPE_PHARMACIENS, UUID.randomUUID())));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.ajoutCorrespondance().traiter(
                new AjouterCorrespondanceCommande(TENANT, AnnuaireBanc.GROUPE_PHARMACIENS, null)));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.ajoutCorrespondance().traiter(
                new AjouterCorrespondanceCommande(TENANT, "pharmaciens", role.id().valeur())));
    }

    @Test
    void doitAjouterPuisRetirerUnePlageInterne() {
        // Arrange
        PlageReseauId id = banc.ajoutPlage().traiter(new AjouterPlageCommande(TENANT, "192.168.10.0/24", "Pavillon B"));

        // Act
        banc.retraitPlage().traiter(new RetirerPlageCommande(TENANT, id));

        // Assert
        assertThat(banc.annuaire.plages(TENANT)).extracting(plage -> plage.plage().texte()).containsExactly("10.20.0.0/16");
        assertThatExceptionOfType(PlageIntrouvable.class).isThrownBy(() -> banc.retraitPlage().traiter(new RetirerPlageCommande(TENANT, id)));
    }

    @Test
    void doitRefuserUnePlageEnDoubleOuMalSaisie() {
        // Arrange
        AjouterPlageCommande siege = new AjouterPlageCommande(TENANT, "10.20.0.0/16", "Siège");

        // Act
        Throwable refus = catchThrowable(() -> banc.ajoutPlage().traiter(siege));

        // Assert
        assertThat(refus).isInstanceOf(PlageExistante.class);
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.ajoutPlage().traiter(
                new AjouterPlageCommande(TENANT, "0.0.0.0/0", " "))).satisfies(erreur -> assertThat(erreur.erreurs()).hasSize(2));
    }

    @Test
    void doitDireActifQuandLeSecondFacteurEstConfirme() {
        // Arrange
        Utilisateur utilisateur = banc.inscrire("jtremblay");
        banc.secondFacteurActif(utilisateur);

        // Act
        var etat = banc.etat().traiter(new LireSecondFacteurRequete(TENANT, new SujetUtilisateur("jtremblay")));

        // Assert
        assertThat(etat).contains(new EtatSecondFacteurVue(true, 0));
        assertThat(SecondFacteur.PERIODE_SECONDES).isEqualTo(30);
    }
}
