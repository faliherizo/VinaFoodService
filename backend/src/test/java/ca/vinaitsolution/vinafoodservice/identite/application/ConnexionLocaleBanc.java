package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CompteAnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SecondFacteurMemoire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.EmettreLienReinitialisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirCompteLocalGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CodesLocatairesFixes;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ConnexionLocaleMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.EmetteurSessionLocaleFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.GenerateurJetonReinitialisationFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.HachageMotDePasseFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ParametresSessionMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc des gestionnaires de la connexion locale : doublures des suites de contrat, horloge réglable. */
final class ConnexionLocaleBanc {

    static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    static final CodeOrganisation ORGANISATION = new CodeOrganisation("camp-nord");
    static final String BON = "Cuisine-2026";

    final IdentiteMemoire identite = new IdentiteMemoire();
    final ConnexionLocaleMemoire locale = new ConnexionLocaleMemoire();
    final ParametresSessionMemoire sessions = new ParametresSessionMemoire();
    /** Annuaire, plages internes (la machine locale y est : aucun second facteur), seconds facteurs, comptes d'annuaire, journal. */
    final AnnuaireMemoire annuaire = new AnnuaireMemoire();
    final SecondFacteurMemoire facteurs = new SecondFacteurMemoire();
    final CompteAnnuaireMemoire comptesAnnuaire = new CompteAnnuaireMemoire();
    static final Optional<AdresseReseau> ORIGINE = AdresseReseau.lire("127.0.0.1");
    final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-27T15:00:00Z"));
    final HachageMotDePasseFactice hachage = new HachageMotDePasseFactice();
    /** Calculs Argon2 faits pendant une unité de travail (verrou du compte tenu) : il n'en faut aucun (API4). */
    int calculsSousVerrou;
    /** Ce qu'une autre requête fait pendant la vérification d'un mot de passe (concurrence simulée). */
    Runnable pendantLaVerification = () -> { };
    /** Ce qu'une autre requête fait pendant le hachage d'un nouveau mot de passe (concurrence simulée). */
    Runnable pendantLeHachage = () -> { };
    final GenerateurJetonReinitialisationFactice generateur = new GenerateurJetonReinitialisationFactice();
    final CodesLocatairesFixes codes = new CodesLocatairesFixes().inscrire(ORGANISATION.valeur(), TENANT, true);

    ConnexionLocaleBanc() {
        annuaire.ajouter(new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), TENANT, PlageReseau.lire("127.0.0.0/8"),
                "Machine locale"));
    }
    final List<String> envois = new ArrayList<>();
    /** Clés dont le quota est épuisé (doublure de la limite de débit). */
    final Set<CleDebit> epuisees = new HashSet<>();
    final UniteComptee unite = new UniteComptee();
    /** Envoi qui échoue (panne du courriel) : la demande doit tout de même se terminer normalement. */
    boolean estEnvoiEnPanne;

    /** Unité de travail exécutée sur place ; compte ses exécutions. */
    static final class UniteComptee implements UniteDeTravail {

        int executions;
        boolean estEnCours;

        @Override
        public <T> T executer(Supplier<T> traitement) {
            executions++;
            estEnCours = true;
            try {
                return traitement.get();
            } finally {
                estEnCours = false;
            }
        }
    }

    private final LimiteDebit limite = cle -> epuisees.contains(cle) ? Optional.of(Duration.ofSeconds(30)) : Optional.empty();

    private final EnvoiLienReinitialisation envoi = (courriel, organisation, jeton, validite) -> {
        if (estEnvoiEnPanne) {
            throw new IllegalStateException("courriel indisponible");
        }
        envois.add(courriel.reveler() + "|" + organisation.valeur() + "|" + jeton.reveler() + "|" + validite.toMinutes());
    };

    /** Hachage qui note les calculs faits pendant une unité de travail. */
    private final HachageMotDePasse hachageObserve = new HachageMotDePasse() {
        @Override
        public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
            noter();
            pendantLeHachage.run();
            return hachage.hacher(motDePasse);
        }

        @Override
        public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
            noter();
            pendantLaVerification.run();
            return hachage.verifier(motDePasse, empreinte);
        }

        @Override
        public void verifierFactice(MotDePasse motDePasse) {
            noter();
            hachage.verifierFactice(motDePasse);
        }

        private void noter() {
            calculsSousVerrou += unite.estEnCours ? 1 : 0;
        }
    };

    private final EmetteurSessionLocaleFactice emetteur = new EmetteurSessionLocaleFactice(horloge, Duration.ofHours(8));

    /** Mot de passe redéfini par une autre requête pendant un calcul (concurrence simulée) : le compte n'est plus celui vérifié. */
    int sessionsEmises() {
        return emetteur.emissions();
    }

    void redefinirLeMotDePasse(Utilisateur utilisateur, String motDePasse) {
        CompteLocal compte = locale.charger(TENANT, utilisateur.id()).orElseThrow();
        compte.definirMotDePasse(hachage.hacher(new MotDePasse(motDePasse)));
        locale.enregistrer(compte);
    }

    Utilisateur inscrire(String sujet) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, sujet);
        identite.ajouter(utilisateur);
        return utilisateur;
    }

    void activer() {
        locale.enregistrer(new ParametresConnexionLocale(TENANT, true, 3, 15, 15, 8));
    }

    /** Utilisateur actif, connexion locale active, compte local doté du mot de passe {@value #BON}. */
    Utilisateur compteAvecMotDePasse(String sujet) {
        activer();
        Utilisateur utilisateur = inscrire(sujet);
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte(sujet + "@exemple.qc.ca"));
        compte.definirMotDePasse(hachage.hacher(new MotDePasse(BON)));
        locale.enregistrer(compte);
        return utilisateur;
    }

    String jetonNumero(int numero) {
        return GenerateurJetonReinitialisationFactice.jetonNumero(numero);
    }

    String empreinteDuJeton(int numero) {
        return generateur.empreinte(new JetonReinitialisation(jetonNumero(numero)));
    }

    SujetUtilisateur sujet(String valeur) {
        return new SujetUtilisateur(valeur);
    }

    private RechercheCompteLocal recherche() {
        return new RechercheCompteLocal(locale, identite, locale);
    }

    private EmettreLienReinitialisationGestionnaire emettre() {
        return new EmettreLienReinitialisationGestionnaire(locale, generateur, envoi, horloge);
    }

    OuvrirSessionLocaleGestionnaire ouverture() {
        return new OuvrirSessionLocaleGestionnaire(codes, recherche(), locale,
                new OuvrirSessionLocaleGestionnaire.Services(hachageObserve, conclusion(), comptesAnnuaire, unite, horloge));
    }

    /** Connexion locale qui aboutit à une session (depuis une plage interne). */
    SessionLocaleVue ouvrir(OuvrirSessionLocaleCommande commande) {
        return ouverture().traiter(commande).session().orElseThrow();
    }

    ConclureAuthentificationGestionnaire conclusion() {
        return new ConclureAuthentificationGestionnaire(new ConclureAuthentificationGestionnaire.Donnees(annuaire, facteurs, facteurs),
                new ConclureAuthentificationGestionnaire.Services(generateur, emetteur, sessions, comptesAnnuaire, horloge));
    }

    EmetteurSessionLocaleFactice emetteur() {
        return emetteur;
    }

    DemanderReinitialisationGestionnaire demande() {
        return new DemanderReinitialisationGestionnaire(codes, recherche(), locale,
                new DemanderReinitialisationGestionnaire.Emission(emettre(), limite, horloge));
    }

    DefinirMotDePasseGestionnaire definition() {
        return new DefinirMotDePasseGestionnaire(new DefinirMotDePasseGestionnaire.Donnees(locale, identite, locale, locale),
                new DefinirMotDePasseGestionnaire.Services(codes, generateur, hachageObserve, unite, horloge));
    }

    OuvrirCompteLocalGestionnaire ouvertureCompte() {
        return new OuvrirCompteLocalGestionnaire(locale, identite, locale, new OuvrirCompteLocalGestionnaire.Emission(emettre(), codes));
    }

    FermerSessionsLocalesGestionnaire fermeture() {
        return new FermerSessionsLocalesGestionnaire(identite, new FermerSessionsLocalesGestionnaire.Comptes(locale, comptesAnnuaire),
                comptesAnnuaire, unite);
    }

    RenouvelerSessionLocaleGestionnaire renouvellement() {
        return new RenouvelerSessionLocaleGestionnaire(new RenouvelerSessionLocaleGestionnaire.Recherches(recherche(),
                new RechercheCompteAnnuaire(annuaire, identite, comptesAnnuaire)), annuaire, sessions,
                new RenouvelerSessionLocaleGestionnaire.Emission(emetteur, horloge));
    }

    ControlerDebitGestionnaire debit() {
        return new ControlerDebitGestionnaire(limite);
    }

    DefinirParametresConnexionLocaleGestionnaire parametres() {
        return new DefinirParametresConnexionLocaleGestionnaire(locale);
    }

    LireParametresConnexionLocaleGestionnaire lectureParametres() {
        return new LireParametresConnexionLocaleGestionnaire(locale);
    }

    LirePolitiqueMotDePasseGestionnaire politique() {
        return new LirePolitiqueMotDePasseGestionnaire(codes, locale);
    }
}
