package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReauthentifierCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReauthentifierGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ReauthentificationRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.BON;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.INTERNE;
import static ca.vinaitsolution.vinafoodservice.identite.application.AnnuaireBanc.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Ré-authentification avant l'enrôlement (ASVS V3.7.1, ADR 0045) : plage interne exigée, puis le mot de passe de la méthode de session ;
 * ressaisies limitées par personne et échecs comptés sur le compte, délai progressif compris (VM-06b, ADR 0058).
 */
class ReauthentificationTest {

    private final AnnuaireBanc banc = new AnnuaireBanc();

    private static ReauthentifierCommande locale(String motDePasse) {
        return new ReauthentifierCommande(TENANT, new SujetUtilisateur("mlocale"),
                new Reauthentification(MethodeAuthentification.LOCALE, new MotDePasse(motDePasse), INTERNE));
    }

    @Test
    void doitAdmettreLeBonMotDePasseDuCompteLocalDepuisLeReseauInterne() {
        // Arrange
        banc.compteLocal("mlocale");

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale(BON)));

        // Assert
        assertThat(refus).isNull();
        assertThat(banc.comptes.natures()).isEmpty();
    }

    @Test
    void doitRefuserUnMotDePasseLocalFauxEtLeJournaliser() {
        // Arrange
        banc.compteLocal("mlocale");

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2026")));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
        assertThat(banc.comptes.natures()).containsExactly(EvenementAcces.Nature.REAUTHENTIFICATION_REFUSEE);
    }

    @Test
    void doitRefuserSansCompteLocalApresUneVerificationFactice() {
        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale(BON)));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
        assertThat(banc.hachage.factices()).isEqualTo(1);
    }

    @Test
    void doitRefuserParLAnnuaireQuandLAnnuaireDuTenantEstInactif() {
        // Arrange
        banc.compteLocal("jtremblay");
        ReauthentifierCommande parAnnuaire = new ReauthentifierCommande(TENANT, new SujetUtilisateur("jtremblay"),
                AnnuaireBanc.preuve());

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(parAnnuaire));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
        assertThat(banc.ad.liaisons()).isZero();
    }

    @Test
    void doitAdmettreLeBonMotDePasseDAnnuaire() {
        // Arrange
        banc.enrolable("jtremblay");

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(new ReauthentifierCommande(TENANT,
                new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve())));

        // Assert
        assertThat(refus).isNull();
        assertThat(banc.ad.liaisons()).isEqualTo(1);
    }

    @Test
    void doitExigerUneAdresseSourceLisibleDansUnePlageInterne() {
        // Arrange
        banc.compteLocal("mlocale");
        ReauthentifierCommande sansOrigine = new ReauthentifierCommande(TENANT, new SujetUtilisateur("mlocale"),
                new Reauthentification(MethodeAuthentification.LOCALE, new MotDePasse(BON), Optional.empty()));

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(sansOrigine));

        // Assert
        assertThat(refus).isInstanceOf(EnrolementRequis.class);
        assertThat(banc.hachage.factices()).isZero();
    }

    private ReauthentifierCommande annuaire(String motDePasse) {
        return new ReauthentifierCommande(TENANT, new SujetUtilisateur("jtremblay"), AnnuaireBanc.preuve(motDePasse, INTERNE));
    }

    @Test
    void doitCompterLEchecDuCompteLocal() {
        // Arrange
        Utilisateur utilisateur = banc.compteLocal("mlocale");

        // Act
        catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2026")));

        // Assert
        assertThat(banc.locale.charger(TENANT, utilisateur.id()).orElseThrow().etat().echecs()).isEqualTo(1);
    }

    @Test
    void doitRefuserLeBonMotDePasseLocalPendantLeDelaiImposeParDesRessaisiesFausses() {
        // Arrange
        banc.compteLocal("mlocale");
        catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2026")));
        catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2027")));
        catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2028")));

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale(BON)));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
    }

    @Test
    void doitCompterLEchecDuCompteDAnnuaire() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");

        // Act
        catchThrowable(() -> banc.reauthentification().traiter(annuaire("Mauvais-2026")));

        // Assert
        assertThat(banc.comptes.charger(TENANT, utilisateur.id()).orElseThrow().etat().echecs()).isEqualTo(1);
    }

    @Test
    void doitNeRienCompterPourUnCompteDAnnuaireEnDelaiDAttente() {
        // Arrange
        Utilisateur utilisateur = banc.enrolable("jtremblay");
        CompteAnnuaire compte = banc.comptes.charger(TENANT, utilisateur.id()).orElseThrow();
        compte.enregistrerEchec(banc.horloge.maintenant());
        compte.enregistrerEchec(banc.horloge.maintenant());
        compte.enregistrerEchec(banc.horloge.maintenant());
        compte.enregistrerEchec(banc.horloge.maintenant());
        compte.enregistrerEchec(banc.horloge.maintenant());
        compte.enregistrerEchec(banc.horloge.maintenant());
        banc.comptes.enregistrer(compte);

        // Act
        catchThrowable(() -> banc.reauthentification().traiter(annuaire(BON)));

        // Assert
        assertThat(banc.comptes.charger(TENANT, utilisateur.id()).orElseThrow().etat().echecs()).isEqualTo(6);
        assertThat(banc.ad.liaisons()).isZero();
    }

    @Test
    void doitNeRienCompterSansCompte() {
        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale("Mauvais-2026")));

        // Assert
        assertThat(refus).isInstanceOf(ReauthentificationRefusee.class);
    }

    @Test
    void doitRefuserAuDelaDuQuotaDeRessaisiesDeLaPersonneAvantToutCalcul() {
        // Arrange
        banc.compteLocal("mlocale");
        banc.debit.epuiser(new CleDebit(CleDebit.Portee.REAUTHENTIFICATION, TENANT.valeur() + "/mlocale"));

        // Act
        Throwable refus = catchThrowable(() -> banc.reauthentification().traiter(locale(BON)));

        // Assert
        assertThat(refus).isInstanceOf(DebitDepasse.class).hasMessage(ReauthentifierGestionnaire.DEBIT_DEPASSE);
    }
}
