package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal.CompteTrouve;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ConnexionLocaleMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Compte local, paramètres du tenant, lien de réinitialisation et recherche d'un compte (VM-02, CA-2, CA-3, CA-6, CA-7). */
class ConnexionLocaleDomaineTest {

    private static final Instant INSTANT = Instant.parse("2026-11-27T15:00:00Z");
    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final ParametresConnexionLocale TROIS_ESSAIS = new ParametresConnexionLocale(TENANT, true, 3, 15, 15, 8);
    private static final EmpreinteMotDePasse EMPREINTE = new EmpreinteMotDePasse("$argon2id$x");

    private static CompteLocal compteAvecMotDePasse() {
        CompteLocal compte = CompteLocal.ouvrir(IdentiteFabrique.utilisateur(TENANT, "jtremblay"), new CourrielCompte("j@exemple.qc.ca"));
        compte.definirMotDePasse(EMPREINTE);
        return compte;
    }

    @Test
    void doitOuvrirUnCompteSansMotDePasseQuiNAuthentifiePersonne() {
        // Act
        CompteLocal compte = CompteLocal.ouvrir(IdentiteFabrique.utilisateur(TENANT, "jtremblay"), new CourrielCompte("j@exemple.qc.ca"));

        // Assert
        assertThat(compte.peutSAuthentifier(INSTANT)).isFalse();
        assertThat(compte.etat().generation()).isZero();
        assertThat(compte.locataire()).isEqualTo(TENANT);
    }

    @Test
    void doitImposerUnDelaiDUneSecondeAuPremierEchecAuDelaDuSeuil() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);

        // Act
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);

        // Assert
        assertThat(compte.peutSAuthentifier(INSTANT.plusMillis(999))).isFalse();
        assertThat(compte.peutSAuthentifier(INSTANT.plusSeconds(1))).isTrue();
        assertThat(compte.etat().echecs()).isEqualTo(3);
    }

    @ParameterizedTest(name = "rang {0} → {1} s")
    @CsvSource({"0, 1", "1, 2", "5, 32", "9, 512", "10, 900", "16, 900", "17, 900", "40, 900"})
    void doitDoublerLeDelaiSansDepasserLeDelaiMaximal(int rang, long secondes) {
        // Act
        Duration delai = CompteLocal.delai(rang, Duration.ofMinutes(15));

        // Assert
        assertThat(delai).isEqualTo(Duration.ofSeconds(secondes));
    }

    @Test
    void doitBornerLeRetardQuUnTiersPeutImposerALaPersonne() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();
        Instant instant = INSTANT;
        compte.enregistrerEchec(instant, TROIS_ESSAIS);
        compte.enregistrerEchec(instant, TROIS_ESSAIS);
        compte.enregistrerEchec(instant, TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(1)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(2)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(3)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(4)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(5)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(6)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(7)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(8)), TROIS_ESSAIS);
        compte.enregistrerEchec(instant.plus(Duration.ofHours(9)), TROIS_ESSAIS);

        // Act
        compte.enregistrerEchec(instant.plus(Duration.ofHours(10)), TROIS_ESSAIS);

        // Assert
        assertThat(compte.peutSAuthentifier(instant.plus(Duration.ofHours(10)).plus(Duration.ofMinutes(15)))).isTrue();
        assertThat(compte.estEnAttente(instant.plus(Duration.ofHours(10)).plus(Duration.ofMinutes(14)))).isTrue();
    }

    @Test
    void doitFermerLesSessionsSansToucherAuMotDePasse() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();
        int generation = compte.etat().generation();

        // Act
        compte.revoquerSessions();

        // Assert
        assertThat(compte.etat().generation()).isEqualTo(generation + 1);
        assertThat(compte.etat().empreinte()).contains(EMPREINTE);
    }

    @Test
    void doitDonnerLaDureeDuDelaiDInactivite() {
        // Act
        Duration duree = new DelaiInactivite(45).duree();

        // Assert
        assertThat(duree).isEqualTo(Duration.ofMinutes(45));
    }

    @Test
    void doitCompterLesEchecsAvantLeSeuil() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();

        // Act
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);

        // Assert
        assertThat(compte.etat().echecs()).isEqualTo(1);
        assertThat(compte.peutSAuthentifier(INSTANT)).isTrue();
    }

    @Test
    void doitRemettreLesEchecsAZeroApresUnSucces() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);

        // Act
        compte.enregistrerSucces();

        // Assert
        assertThat(compte.etat().echecs()).isZero();
        assertThat(compte.etat().essaiPermisLe()).isEmpty();
    }

    @Test
    void doitLeverLeVerrouillageEtAvancerLaGenerationEnDefinissantLeMotDePasse() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();
        int generation = compte.etat().generation();
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);
        compte.enregistrerEchec(INSTANT, TROIS_ESSAIS);

        // Act
        compte.definirMotDePasse(new EmpreinteMotDePasse("$argon2id$nouvelle"));

        // Assert
        assertThat(compte.etat().generation()).isEqualTo(generation + 1);
        assertThat(compte.peutSAuthentifier(INSTANT)).isTrue();
        assertThat(compte.etat().empreinte()).contains(new EmpreinteMotDePasse("$argon2id$nouvelle"));
    }

    @Test
    void doitChangerLAdresseDuCompte() {
        // Arrange
        CompteLocal compte = compteAvecMotDePasse();

        // Act
        compte.changerCourriel(new CourrielCompte("autre@exemple.qc.ca"));

        // Assert
        assertThat(compte.courriel()).isEqualTo(new CourrielCompte("autre@exemple.qc.ca"));
        assertThatNullPointerException().isThrownBy(() -> compte.changerCourriel(null));
    }

    @Test
    void doitRendreDesParametresInactifsParDefaut() {
        // Act
        ParametresConnexionLocale defaut = ParametresConnexionLocale.parDefaut(TENANT);

        // Assert
        assertThat(defaut.estActive()).isFalse();
        assertThat(defaut.verrouillage()).isEqualTo(Duration.ofMinutes(15));
        assertThat(defaut.validiteLien()).isEqualTo(Duration.ofMinutes(15));
        assertThat(defaut.longueurMinimale()).isEqualTo(8);
        assertThat(defaut.essaisMaximum()).isEqualTo(5);
    }

    @Test
    void doitRefuserChaqueParametreHorsBornesSurSonChamp() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ParametresConnexionLocale(TENANT, true, 2, 0, 61, 65))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("essaisMaximum", "identite.connexion-locale.essaisMaximum-invalide"),
                        new ErreurChamp("verrouillageMinutes", "identite.connexion-locale.verrouillageMinutes-invalide"),
                        new ErreurChamp("validiteLienMinutes", "identite.connexion-locale.validiteLienMinutes-invalide"),
                        new ErreurChamp("longueurMinimale", "identite.connexion-locale.longueurMinimale-invalide")));
    }

    @Test
    void doitRefuserDesParametresAuDessusDesBornes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ParametresConnexionLocale(TENANT, true, 11, 1441, 4, 7))
                .satisfies(refus -> assertThat(refus.erreurs()).hasSize(4));
    }

    @Test
    void doitEmettreUnLienQuiExpireEtBloqueUneRafale() {
        // Act
        LienReinitialisation lien = LienReinitialisation.emettre(compteAvecMotDePasse(), "e".repeat(64), INSTANT, Duration.ofMinutes(15));

        // Assert
        assertThat(lien.estExpire(INSTANT.plus(Duration.ofMinutes(14)))).isFalse();
        assertThat(lien.estExpire(INSTANT.plus(Duration.ofMinutes(15)))).isTrue();
        assertThat(lien.estRecent(INSTANT.plusSeconds(59))).isTrue();
        assertThat(lien.estRecent(INSTANT.plusSeconds(60))).isFalse();
    }

    @Test
    void doitTrouverLeCompteDUnUtilisateurActifQuandLaConnexionLocaleEstActive() {
        // Arrange
        Monde monde = new Monde();
        Utilisateur utilisateur = monde.inscrire("jtremblay");
        monde.locale.enregistrer(TROIS_ESSAIS);
        monde.locale.enregistrer(CompteLocal.ouvrir(utilisateur, new CourrielCompte("j@exemple.qc.ca")));

        // Act
        Optional<CompteTrouve> trouve = monde.recherche().rechercher(TENANT, new SujetUtilisateur("jtremblay"));

        // Assert
        assertThat(trouve).get().satisfies(compte -> {
            assertThat(compte.utilisateur().id()).isEqualTo(utilisateur.id());
            assertThat(compte.parametres()).isEqualTo(TROIS_ESSAIS);
            assertThat(compte.compte().utilisateur()).isEqualTo(utilisateur.id());
        });
    }

    @Test
    void doitNeRienTrouverSansConnexionLocaleActive() {
        // Arrange
        Monde monde = new Monde();
        Utilisateur utilisateur = monde.inscrire("jtremblay");
        monde.locale.enregistrer(ParametresConnexionLocale.parDefaut(TENANT));
        monde.locale.enregistrer(CompteLocal.ouvrir(utilisateur, new CourrielCompte("j@exemple.qc.ca")));

        // Act
        Optional<CompteTrouve> trouve = monde.recherche().rechercher(TENANT, new SujetUtilisateur("jtremblay"));

        // Assert
        assertThat(trouve).isEmpty();
    }

    @Test
    void doitNeRienTrouverPourUnUtilisateurDesactiveOuSansCompte() {
        // Arrange
        Monde monde = new Monde();
        Utilisateur desactive = monde.inscrire("desactive");
        monde.inscrire("sans-compte");
        monde.locale.enregistrer(TROIS_ESSAIS);
        monde.locale.enregistrer(CompteLocal.ouvrir(desactive, new CourrielCompte("d@exemple.qc.ca")));
        desactive.desactiver();
        monde.identite.mettreAJour(desactive);

        // Act
        Optional<CompteTrouve> trouve = monde.recherche().rechercher(TENANT, new SujetUtilisateur("desactive"));

        // Assert
        assertThat(trouve).isEmpty();
        assertThat(monde.recherche().rechercher(TENANT, new SujetUtilisateur("sans-compte"))).isEmpty();
        assertThat(monde.recherche().rechercher(TENANT, new SujetUtilisateur("inconnu"))).isEmpty();
    }

    @Test
    void doitExigerUnResultatComplet() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, "x-y");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new CompteTrouve(TROIS_ESSAIS, utilisateur, null));
    }

    /** Doublures du module, un tenant. */
    private static final class Monde {

        private final IdentiteMemoire identite = new IdentiteMemoire();
        private final ConnexionLocaleMemoire locale = new ConnexionLocaleMemoire();

        Utilisateur inscrire(String sujet) {
            Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, sujet);
            identite.ajouter(utilisateur);
            return utilisateur;
        }

        RechercheCompteLocal recherche() {
            return new RechercheCompteLocal(locale, identite, locale);
        }
    }
}
