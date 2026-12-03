package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.EmettreLienReinitialisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirCompteLocalGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.transaction.adaptateur.UniteDeTravailIdentiteAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurJetonReinitialisationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.courriel.adaptateur.EnvoiLienReinitialisationAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.HachageMotDePasseAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionLocale;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.transaction.support.TransactionTemplate;

import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Connexion par compte local, politique de mot de passe et réinitialisation en libre-service (VM-02, ADR 0039). */
@Configuration
public class ConfigurationConnexionLocale {

    private final Horloge horloge;
    private final CodesLocataires codes;
    private final UniteDeTravail unite;

    public ConfigurationConnexionLocale(Horloge horloge, CodesLocataires codes, TransactionTemplate transactions) {
        this.unite = new UniteDeTravailIdentiteAdaptateur(transactions);
        this.horloge = horloge;
        this.codes = codes;
    }

    @Bean
    HachageMotDePasse hachageMotDePasse(ProprietesConnexionLocale proprietes) {
        return new HachageMotDePasseAdaptateur(proprietes.calculsSimultanes(), proprietes.attenteCalcul());
    }

    /** Quotas des routes anonymes, des liens émis par compte et des ressaisies du mot de passe (VM-06b), en mémoire de l'instance (le pare-feu applicatif borne l'ensemble). */
    @Bean
    LimiteDebit limiteDebit(ProprietesConnexionLocale proprietes) {
        return new LimiteDebitMemoireAdaptateur(Map.of(CleDebit.Portee.ORIGINE, quota(proprietes.parOrigine()),
                CleDebit.Portee.ORIGINE_IDENTIFIANT, quota(proprietes.parOrigineIdentifiant()),
                CleDebit.Portee.ORGANISATION, quota(proprietes.parOrganisation()),
                CleDebit.Portee.LIENS_DU_COMPTE, quota(proprietes.liensParCompte()),
                CleDebit.Portee.REAUTHENTIFICATION, quota(proprietes.reauthentifications())), horloge);
    }

    private static LimiteDebitMemoireAdaptateur.Quota quota(ProprietesConnexionLocale.Quota quota) {
        return new LimiteDebitMemoireAdaptateur.Quota(quota.maximum(), quota.fenetre());
    }

    @Bean
    ControlerDebitGestionnaire controlerDebitGestionnaire(LimiteDebit limite) {
        return new ControlerDebitGestionnaire(limite);
    }

    @Bean
    FermerSessionsLocalesGestionnaire fermerSessionsLocalesGestionnaire(UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                                                                        CompteAnnuaireRepository annuaire, JournalAcces journal) {
        return new FermerSessionsLocalesGestionnaire(utilisateurs, new FermerSessionsLocalesGestionnaire.Comptes(comptes, annuaire),
                journal, unite);
    }

    @Bean
    RenouvelerSessionLocaleGestionnaire renouvelerSessionLocaleGestionnaire(RenouvelerSessionLocaleGestionnaire.Recherches recherches,
                                                                            PlageReseauRepository plages,
                                                                            ParametresSessionRepository sessions,
                                                                            EmetteurSessionLocale emetteur) {
        return new RenouvelerSessionLocaleGestionnaire(recherches, plages, sessions,
                new RenouvelerSessionLocaleGestionnaire.Emission(emetteur, horloge));
    }

    @Bean
    RenouvelerSessionLocaleGestionnaire.Recherches recherchesRenouvellement(RechercheCompteLocal locale,
                                                                            RechercheCompteAnnuaire annuaire) {
        return new RenouvelerSessionLocaleGestionnaire.Recherches(locale, annuaire);
    }

    @Bean
    GenerateurJetonReinitialisation generateurJetonReinitialisation() {
        return new GenerateurJetonReinitialisationAdaptateur(GenerateurJetonReinitialisationAdaptateur.SHA_256);
    }

    @Bean
    EmetteurSessionLocale emetteurSessionLocale(CleSessionLocale cle) {
        return new EmetteurSessionLocaleAdaptateur(cle, horloge);
    }

    /** Envois des liens hors de la requête ; fermé avec le contexte (envois en cours achevés). */
    @Bean(destroyMethod = "close")
    ExecutorService executeurLiensReinitialisation() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    EnvoiLienReinitialisation envoiLienReinitialisation(ExpediteurCourriel expediteur, MessageSource messages,
                                                        ProprietesConnexionLocale proprietes, Environment environnement) {
        if (proprietes.adresseApplication().isEmpty() && !environnement.matchesProfiles("local", "test")) {
            throw new IllegalStateException("Adresse publique de l'application absente : VINAFOOD_ADRESSE_APPLICATION");
        }
        return new EnvoiLienReinitialisationAdaptateur(expediteur, messages, proprietes, executeurLiensReinitialisation());
    }

    @Bean
    RechercheCompteLocal rechercheCompteLocal(ParametresConnexionLocaleRepository parametres, UtilisateurRepository utilisateurs,
                                              CompteLocalRepository comptes) {
        return new RechercheCompteLocal(parametres, utilisateurs, comptes);
    }

    @Bean
    OuvrirSessionLocaleGestionnaire ouvrirSessionLocaleGestionnaire(RechercheCompteLocal recherche, CompteLocalRepository comptes,
                                                                    OuvrirSessionLocaleGestionnaire.Services services) {
        return new OuvrirSessionLocaleGestionnaire(codes, recherche, comptes, services);
    }

    @Bean
    OuvrirSessionLocaleGestionnaire.Services servicesOuvertureSessionLocale(HachageMotDePasse hachage,
                                                                            ConclureAuthentificationGestionnaire conclusion,
                                                                            JournalAcces journal) {
        return new OuvrirSessionLocaleGestionnaire.Services(hachage, conclusion, journal, unite, horloge);
    }

    @Bean
    EmettreLienReinitialisationGestionnaire emettreLienReinitialisationGestionnaire(LienReinitialisationRepository liens,
                                                                                    GenerateurJetonReinitialisation generateur,
                                                                                    EnvoiLienReinitialisation envoi) {
        return new EmettreLienReinitialisationGestionnaire(liens, generateur, envoi, horloge);
    }

    @Bean
    DemanderReinitialisationGestionnaire demanderReinitialisationGestionnaire(RechercheCompteLocal recherche,
                                                                              LienReinitialisationRepository liens,
                                                                              DemanderReinitialisationGestionnaire.Emission emission) {
        return new DemanderReinitialisationGestionnaire(codes, recherche, liens, emission);
    }

    @Bean
    DemanderReinitialisationGestionnaire.Emission emissionReinitialisation(EmettreLienReinitialisationGestionnaire emettre,
                                                                           LimiteDebit limite) {
        return new DemanderReinitialisationGestionnaire.Emission(emettre, limite, horloge);
    }

    @Bean
    DefinirMotDePasseGestionnaire definirMotDePasseGestionnaire(DefinirMotDePasseGestionnaire.Donnees donnees,
                                                                GenerateurJetonReinitialisation generateur, HachageMotDePasse hachage) {
        return new DefinirMotDePasseGestionnaire(donnees,
                new DefinirMotDePasseGestionnaire.Services(codes, generateur, hachage, unite, horloge));
    }

    @Bean
    DefinirMotDePasseGestionnaire.Donnees donneesDefinitionMotDePasse(ParametresConnexionLocaleRepository parametres,
                                                                     UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                                                                     LienReinitialisationRepository liens) {
        return new DefinirMotDePasseGestionnaire.Donnees(parametres, utilisateurs, comptes, liens);
    }

    @Bean
    OuvrirCompteLocalGestionnaire ouvrirCompteLocalGestionnaire(ParametresConnexionLocaleRepository parametres,
                                                                UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                                                                EmettreLienReinitialisationGestionnaire emettre) {
        return new OuvrirCompteLocalGestionnaire(parametres, utilisateurs, comptes, new OuvrirCompteLocalGestionnaire.Emission(emettre, codes));
    }

    @Bean
    DefinirParametresConnexionLocaleGestionnaire definirParametresConnexionLocaleGestionnaire(
            ParametresConnexionLocaleRepository parametres) {
        return new DefinirParametresConnexionLocaleGestionnaire(parametres);
    }

    @Bean
    LireParametresConnexionLocaleGestionnaire lireParametresConnexionLocaleGestionnaire(ParametresConnexionLocaleRepository parametres) {
        return new LireParametresConnexionLocaleGestionnaire(parametres);
    }

    @Bean
    LirePolitiqueMotDePasseGestionnaire lirePolitiqueMotDePasseGestionnaire(ParametresConnexionLocaleRepository parametres) {
        return new LirePolitiqueMotDePasseGestionnaire(codes, parametres);
    }
}
