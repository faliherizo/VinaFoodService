package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.VerifierSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AjouterCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AjouterPlageGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConfigurerAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConfirmerEnrolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DemarrerEnrolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReauthentifierGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReinitialiserSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerPlageGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.VerifierSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SecretsAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireModesConnexionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireParametresAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireSecondFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AuthentificationAnnuaireFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CodesLocatairesFixes;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CompteAnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ConnexionLocaleMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CryptographieSecondFacteurFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.EmetteurSessionLocaleFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.GenerateurJetonReinitialisationFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.HachageMotDePasseFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.LimiteDebitComptee;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ParametresSessionMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SecondFacteurMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc des gestionnaires de l'annuaire et du second facteur (VM-06) : doublures des suites de contrat, horloge réglable. */
final class AnnuaireBanc {

    static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    static final CodeOrganisation ORGANISATION = new CodeOrganisation("camp-nord");
    static final String GROUPE_PHARMACIENS = "cn=pharmaciens,ou=groupes,dc=demo,dc=local";
    static final String GROUPE_INFIRMIERES = "cn=infirmieres,ou=groupes,dc=demo,dc=local";
    static final String BON = "Annuaire-2026";
    static final Optional<AdresseReseau> INTERNE = AdresseReseau.lire("10.20.1.5");
    static final Optional<AdresseReseau> EXTERNE = AdresseReseau.lire("203.0.113.9");

    final IdentiteMemoire identite = new IdentiteMemoire();
    final AnnuaireMemoire annuaire = new AnnuaireMemoire();
    final SecondFacteurMemoire facteurs = new SecondFacteurMemoire();
    final CompteAnnuaireMemoire comptes = new CompteAnnuaireMemoire();
    final ConnexionLocaleMemoire locale = new ConnexionLocaleMemoire();
    /** Ressaisies du mot de passe permises par personne (VM-06b) : cinq, assez pour atteindre le délai d'un compte local. */
    final LimiteDebitComptee debit = new LimiteDebitComptee(5);
    final ParametresSessionMemoire sessions = new ParametresSessionMemoire();
    final HorlogeReglable horloge = new HorlogeReglable(Instant.ofEpochSecond(1_800_012_345L));
    final HachageMotDePasseFactice hachage = new HachageMotDePasseFactice();
    final GenerateurJetonReinitialisationFactice jetons = new GenerateurJetonReinitialisationFactice();
    final CryptographieSecondFacteurFactice cryptographie = new CryptographieSecondFacteurFactice();
    final AuthentificationAnnuaireFactice ad = new AuthentificationAnnuaireFactice();
    final CodesLocatairesFixes codes = new CodesLocatairesFixes().inscrire(ORGANISATION.valeur(), TENANT, true);
    final EmetteurSessionLocaleFactice emetteur = new EmetteurSessionLocaleFactice(horloge, Duration.ofHours(8));
    final UniteDeTravail unite = new UniteDeTravail() {
        @Override
        public <T> T executer(Supplier<T> traitement) {
            return traitement.get();
        }
    };
    /** Le coffre fournit-il le secret du compte de service ? */
    boolean estSecretFourni = true;
    final SecretsAnnuaire secrets = locataire -> estSecretFourni;

    AnnuaireBanc() {
        annuaire.ajouter(new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), TENANT, PlageReseau.lire("10.20.0.0/16"), "Siège"));
    }

    /** Annuaire actif, utilisateur inscrit de cet identifiant, membre du groupe des pharmaciens, qui donne un rôle. */
    Role annuaireActifAvecPharmacien(String identifiant) {
        annuaire.enregistrer(AnnuaireFabrique.actif(TENANT), VersionAgregat.INITIALE);
        Role role = IdentiteFabrique.role(TENANT, "pharm", "pharmacie.lire");
        identite.ajouter(role);
        annuaire.ajouter(new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), TENANT, new NomDistinctif(GROUPE_PHARMACIENS),
                role.id()));
        inscrire(identifiant);
        ad.inscrire(identifiant, BON, GROUPE_PHARMACIENS);
        return role;
    }

    Utilisateur inscrire(String sujet) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, sujet);
        identite.ajouter(utilisateur);
        return utilisateur;
    }

    /** Second facteur actif pour cet utilisateur (secret de la doublure), dernier pas accepté il y a longtemps. */
    void secondFacteurActif(Utilisateur utilisateur) {
        SecondFacteur facteur = SecondFacteur.enAttente(TENANT, utilisateur.id(),
                cryptographie.chiffrer(TENANT, utilisateur.id(), cryptographie.secret()));
        facteurs.enregistrer(facteur);
        facteur.activer(codeAuPas(SecondFacteur.pas(horloge.maintenant()) - 100, utilisateur), horloge.maintenant().minusSeconds(100 * SecondFacteur.PERIODE_SECONDES),
                pas -> codeAuPas(pas, utilisateur));
        facteurs.enregistrer(facteur);
    }

    /** Code TOTP attendu pour ce pas, avec le secret de l'utilisateur. */
    String codeAuPas(long pas, Utilisateur utilisateur) {
        SecondFacteur facteur = facteurs.charger(TENANT, utilisateur.id()).orElse(null);
        byte premier = facteur == null ? 1 : cryptographie.dechiffrer(TENANT, utilisateur.id(), facteur.secret()).reveler()[0];
        return String.format("%06d", Math.floorMod(pas * 31 + premier, 1_000_000));
    }

    String codeCourant(Utilisateur utilisateur) {
        return codeAuPas(SecondFacteur.pas(horloge.maintenant()), utilisateur);
    }

    OuvrirSessionAnnuaireCommande connexion(String identifiant, String motDePasse, Optional<AdresseReseau> origine) {
        return new OuvrirSessionAnnuaireCommande(ORGANISATION, new SujetUtilisateur(identifiant), new MotDePasse(motDePasse), origine);
    }

    VerifierSecondFacteurCommande verification(IssueConnexionVue issue, String code) {
        return new VerifierSecondFacteurCommande(ORGANISATION, issue.defi().orElseThrow().valeur(), new CodeVerification(code), EXTERNE);
    }

    ConclureAuthentificationGestionnaire conclusion() {
        return new ConclureAuthentificationGestionnaire(new ConclureAuthentificationGestionnaire.Donnees(annuaire, facteurs, facteurs),
                new ConclureAuthentificationGestionnaire.Services(jetons, emetteur, sessions, comptes, horloge));
    }

    OuvrirSessionAnnuaireGestionnaire ouverture() {
        return new OuvrirSessionAnnuaireGestionnaire(new OuvrirSessionAnnuaireGestionnaire.Donnees(annuaire, identite, comptes, annuaire,
                annuaire), new OuvrirSessionAnnuaireGestionnaire.Services(codes, ad, hachage, conclusion(), comptes, unite, horloge));
    }

    VerifierSecondFacteurGestionnaire verificateur() {
        return new VerifierSecondFacteurGestionnaire(new VerifierSecondFacteurGestionnaire.Donnees(facteurs, facteurs, identite),
                new VerifierSecondFacteurGestionnaire.Services(codes, new VerifierSecondFacteurGestionnaire.Cryptographie(jetons,
                        cryptographie, cryptographie, cryptographie), conclusion(), comptes, unite, horloge));
    }

    ReauthentifierGestionnaire reauthentification() {
        return new ReauthentifierGestionnaire(new ReauthentifierGestionnaire.Donnees(annuaire, new RechercheCompteLocal(locale, identite,
                locale), annuaire, new RechercheCompteAnnuaire(annuaire, identite, comptes)),
                new ReauthentifierGestionnaire.Services(hachage, ad, comptes, horloge),
                new ReauthentifierGestionnaire.Garde(debit, locale, comptes, unite));
    }

    DemarrerEnrolementGestionnaire demarrage() {
        return new DemarrerEnrolementGestionnaire(identite, facteurs, new DemarrerEnrolementGestionnaire.Services(cryptographie,
                cryptographie, cryptographie, reauthentification()));
    }

    ConfirmerEnrolementGestionnaire confirmation() {
        return new ConfirmerEnrolementGestionnaire(identite, facteurs, new ConfirmerEnrolementGestionnaire.Services(cryptographie,
                cryptographie, cryptographie, reauthentification(), comptes, unite, horloge));
    }

    /**
     * Personne qui peut s'enrôler : annuaire actif, inscrite, membre des pharmaciens, compte d'annuaire ouvert (une première connexion
     * réussie).
     */
    Utilisateur enrolable(String sujet) {
        annuaireActifAvecPharmacien(sujet);
        Utilisateur utilisateur = identite.parSujet(TENANT, new SujetUtilisateur(sujet)).orElseThrow();
        comptes.enregistrer(CompteAnnuaire.ouvrir(utilisateur));
        return utilisateur;
    }

    /** Connexion locale active et compte local de ce sujet, doté du mot de passe {@value #BON}. */
    Utilisateur compteLocal(String sujet) {
        locale.enregistrer(new ParametresConnexionLocale(TENANT, true, 3, 15, 15, 8));
        Utilisateur utilisateur = inscrire(sujet);
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte(sujet + "@exemple.qc.ca"));
        compte.definirMotDePasse(hachage.hacher(new MotDePasse(BON)));
        locale.enregistrer(compte);
        return utilisateur;
    }

    /** Mot de passe ressaisi, par l'annuaire, depuis cette origine. */
    static Reauthentification preuve(String motDePasse, Optional<AdresseReseau> origine) {
        return new Reauthentification(MethodeAuthentification.ANNUAIRE, new MotDePasse(motDePasse), origine);
    }

    /** Mot de passe juste, depuis le réseau interne. */
    static Reauthentification preuve() {
        return preuve(BON, INTERNE);
    }

    ReinitialiserSecondFacteurGestionnaire reinitialisation() {
        return new ReinitialiserSecondFacteurGestionnaire(identite, facteurs, comptes);
    }

    LireSecondFacteurGestionnaire etat() {
        return new LireSecondFacteurGestionnaire(identite, facteurs);
    }

    RenouvelerSessionLocaleGestionnaire renouvellement() {
        return new RenouvelerSessionLocaleGestionnaire(new RenouvelerSessionLocaleGestionnaire.Recherches(
                new RechercheCompteLocal(locale, identite, locale), new RechercheCompteAnnuaire(annuaire, identite, comptes)), annuaire,
                sessions, new RenouvelerSessionLocaleGestionnaire.Emission(emetteur, horloge));
    }

    FermerSessionsLocalesGestionnaire fermeture() {
        return new FermerSessionsLocalesGestionnaire(identite, new FermerSessionsLocalesGestionnaire.Comptes(locale, comptes), comptes, unite);
    }

    LireModesConnexionGestionnaire modes() {
        return new LireModesConnexionGestionnaire(codes, locale, annuaire);
    }

    ConfigurerAnnuaireGestionnaire configuration() {
        return new ConfigurerAnnuaireGestionnaire(annuaire, horloge);
    }

    LireParametresAnnuaireGestionnaire lectureParametres() {
        return new LireParametresAnnuaireGestionnaire(annuaire, secrets);
    }

    AjouterCorrespondanceGestionnaire ajoutCorrespondance() {
        return new AjouterCorrespondanceGestionnaire(annuaire, identite, UUID::randomUUID);
    }

    RetirerCorrespondanceGestionnaire retraitCorrespondance() {
        return new RetirerCorrespondanceGestionnaire(annuaire);
    }

    AjouterPlageGestionnaire ajoutPlage() {
        return new AjouterPlageGestionnaire(annuaire, UUID::randomUUID);
    }

    RetirerPlageGestionnaire retraitPlage() {
        return new RetirerPlageGestionnaire(annuaire);
    }

    static Acteur administrateur() {
        return new Acteur("admin-acces");
    }
}
