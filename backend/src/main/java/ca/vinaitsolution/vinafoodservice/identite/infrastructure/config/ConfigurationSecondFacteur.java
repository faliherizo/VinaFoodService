package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConfirmerEnrolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemarrerEnrolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReauthentifierGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReinitialiserSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.VerifierSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurSecondFacteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.CalculTotpAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.ChiffrementSecondFacteurAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.qr.adaptateur.GenerateurCodeQrAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.transaction.adaptateur.UniteDeTravailIdentiteAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** Second facteur TOTP : vérification à la connexion, enrôlement, réinitialisation par l'administrateur (VM-06, ADR 0045). */
@Configuration
public class ConfigurationSecondFacteur {

    private final Horloge horloge;
    private final CodesLocataires codes;
    private final TransactionTemplate transactions;

    public ConfigurationSecondFacteur(Horloge horloge, CodesLocataires codes, TransactionTemplate transactions) {
        this.horloge = horloge;
        this.codes = codes;
        this.transactions = transactions;
    }

    @Bean
    ChiffrementSecondFacteur chiffrementSecondFacteur(ProprietesSecondFacteur proprietes) {
        return new ChiffrementSecondFacteurAdaptateur(proprietes.octets());
    }

    @Bean
    CalculTotp calculTotp() {
        return new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1);
    }

    @Bean
    GenerateurSecondFacteur generateurSecondFacteur() {
        return new GenerateurSecondFacteurAdaptateur(GenerateurSecondFacteurAdaptateur.SHA_256);
    }

    @Bean
    GenerateurCodeQr generateurCodeQr() {
        return new GenerateurCodeQrAdaptateur();
    }

    @Bean
    VerifierSecondFacteurGestionnaire verifierSecondFacteurGestionnaire(VerifierSecondFacteurGestionnaire.Donnees donnees,
                                                                        VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                        ConclureAuthentificationGestionnaire conclusion,
                                                                        JournalAcces journal) {
        return new VerifierSecondFacteurGestionnaire(donnees, new VerifierSecondFacteurGestionnaire.Services(codes, cryptographie,
                conclusion, journal, new UniteDeTravailIdentiteAdaptateur(transactions), horloge));
    }

    @Bean
    VerifierSecondFacteurGestionnaire.Donnees donneesVerificationSecondFacteur(DefiSecondFacteurRepository defis,
                                                                               SecondFacteurRepository facteurs,
                                                                               UtilisateurRepository utilisateurs) {
        return new VerifierSecondFacteurGestionnaire.Donnees(defis, facteurs, utilisateurs);
    }

    @Bean
    VerifierSecondFacteurGestionnaire.Cryptographie cryptographieSecondFacteur(GenerateurJetonReinitialisation jetons,
                                                                               GenerateurSecondFacteur secours, CalculTotp totp,
                                                                               ChiffrementSecondFacteur chiffrement) {
        return new VerifierSecondFacteurGestionnaire.Cryptographie(jetons, secours, totp, chiffrement);
    }

    @Bean
    ReauthentifierGestionnaire reauthentifierGestionnaire(ReauthentifierGestionnaire.Donnees donnees,
                                                          ReauthentifierGestionnaire.Services services,
                                                          ReauthentifierGestionnaire.Garde garde) {
        return new ReauthentifierGestionnaire(donnees, services, garde);
    }

    @Bean
    ReauthentifierGestionnaire.Services servicesReauthentification(HachageMotDePasse hachage, AuthentificationAnnuaire annuaire,
                                                                   JournalAcces journal) {
        return new ReauthentifierGestionnaire.Services(hachage, annuaire, journal, horloge);
    }

    /** VM-06b : ressaisies limitées par personne, échecs comptés sous le verrou du compte (délai progressif de la connexion). */
    @Bean
    ReauthentifierGestionnaire.Garde gardeReauthentification(LimiteDebit limite, CompteLocalRepository locaux,
                                                             CompteAnnuaireRepository annuaire) {
        return new ReauthentifierGestionnaire.Garde(limite, locaux, annuaire, new UniteDeTravailIdentiteAdaptateur(transactions));
    }

    @Bean
    ReauthentifierGestionnaire.Donnees donneesReauthentification(PlageReseauRepository plages, RechercheCompteLocal locale,
                                                                 ParametresAnnuaireRepository annuaire, RechercheCompteAnnuaire comptes) {
        return new ReauthentifierGestionnaire.Donnees(plages, locale, annuaire, comptes);
    }

    @Bean
    DemarrerEnrolementGestionnaire demarrerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs,
                                                                  VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                  ConfigurationSecondFacteur.Enrolement enrolement) {
        return new DemarrerEnrolementGestionnaire(utilisateurs, facteurs, new DemarrerEnrolementGestionnaire.Services(
                cryptographie.secours(), cryptographie.chiffrement(), enrolement.qr(), enrolement.reauthentification()));
    }

    /** Code QR, ré-authentification et journal des accès de l'enrôlement, regroupés pour le câblage. */
    record Enrolement(GenerateurCodeQr qr, ReauthentifierGestionnaire reauthentification, JournalAcces journal) {
    }

    @Bean
    Enrolement enrolementSecondFacteur(GenerateurCodeQr qr, ReauthentifierGestionnaire reauthentification, JournalAcces journal) {
        return new Enrolement(qr, reauthentification, journal);
    }

    @Bean
    ConfirmerEnrolementGestionnaire confirmerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs,
                                                                    VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                    ConfigurationSecondFacteur.Enrolement enrolement) {
        return new ConfirmerEnrolementGestionnaire(utilisateurs, facteurs, new ConfirmerEnrolementGestionnaire.Services(
                cryptographie.secours(), cryptographie.chiffrement(), cryptographie.totp(), enrolement.reauthentification(),
                enrolement.journal(), new UniteDeTravailIdentiteAdaptateur(transactions), horloge));
    }

    @Bean
    ReinitialiserSecondFacteurGestionnaire reinitialiserSecondFacteurGestionnaire(UtilisateurRepository utilisateurs,
                                                                                  SecondFacteurRepository facteurs, JournalAcces journal) {
        return new ReinitialiserSecondFacteurGestionnaire(utilisateurs, facteurs, journal);
    }

    @Bean
    LireSecondFacteurGestionnaire lireSecondFacteurGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs) {
        return new LireSecondFacteurGestionnaire(utilisateurs, facteurs);
    }
}
