package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReauthentifierCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ReauthentificationRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;

import java.time.Instant;
import java.util.Optional;

/**
 * Ré-authentification avant un geste sensible (ASVS V2.5 / V3.7.1, ADR 0045) — l'enrôlement du second facteur. Deux conditions, dans
 * cet ordre : la demande vient d'une plage interne de l'organisme (même règle que le renouvellement d'une session sans second facteur :
 * un jeton {@code pwd} volé et rejoué depuis Internet n'enrôle jamais son propre appareil), puis le mot de passe ressaisi est juste pour
 * la méthode de la session — compte local (Argon2id) ou annuaire (liaison LDAPS). Un compte en délai d'attente est refusé sans
 * vérification ; un compte introuvable coûte une vérification factice. Tout refus est inscrit au journal des accès.
 * <p>VM-06b (API4:2023, ASVS V2.2.1) : une session ouverte ne doit pas servir à éprouver le mot de passe sans limite. Les ressaisies
 * sont comptées par personne ({@link CleDebit.Portee#REAUTHENTIFICATION}, 429 au-delà) et chaque mot de passe refusé est un échec du
 * compte, sous son verrou : le délai progressif de la connexion (même compteur, mêmes paramètres) s'applique à la ressaisie.
 */
public class ReauthentifierGestionnaire {

    public static final String DEBIT_DEPASSE = "identite.reauthentification.debit-depasse";

    private final Donnees donnees;
    private final Services services;
    private final Garde garde;

    /** Plages internes, comptes locaux, paramètres et comptes d'annuaire du tenant. */
    public record Donnees(PlageReseauRepository plages, RechercheCompteLocal comptesLocaux, ParametresAnnuaireRepository annuaire,
                          RechercheCompteAnnuaire comptesAnnuaire) {
    }

    /** Hachage, liaison à l'annuaire, journal des accès et horloge. */
    public record Services(HachageMotDePasse hachage, AuthentificationAnnuaire annuaire, JournalAcces journal, Horloge horloge) {
    }

    /** Limite des ressaisies par personne, comptes relus verrouillés pour compter l'échec, unité de travail (VM-06b). */
    public record Garde(LimiteDebit limite, CompteLocalRepository comptesLocaux, CompteAnnuaireRepository comptesAnnuaire,
                        UniteDeTravail unite) {
    }

    public ReauthentifierGestionnaire(Donnees donnees, Services services, Garde garde) {
        this.donnees = donnees;
        this.services = services;
        this.garde = garde;
    }

    /**
     * @throws EnrolementRequis           demande venue d'hors des plages internes (403)
     * @throws ReauthentificationRefusee mot de passe refusé, compte introuvable ou en délai d'attente (403)
     * @throws DebitDepasse              trop de ressaisies de cette personne dans la fenêtre (429)
     */
    public void traiter(ReauthentifierCommande commande) {
        if (PolitiqueSecondFacteur.estExige(commande.preuve().origine(), donnees.plages().plages(commande.locataire()))) {
            throw new EnrolementRequis();
        }
        garde.limite().consommer(new CleDebit(CleDebit.Portee.REAUTHENTIFICATION, commande.locataire().valeur() + "/"
                + commande.sujet().valeur())).ifPresent(attente -> {
                    throw new DebitDepasse(DEBIT_DEPASSE, attente);
                });
        boolean estAnnuaire = commande.preuve().methode() == MethodeAuthentification.ANNUAIRE;
        boolean estJuste = estAnnuaire ? parAnnuaire(commande) : parCompteLocal(commande);
        if (!estJuste) {
            garde.unite().executer(() -> estAnnuaire ? echecAnnuaire(commande) : echecLocal(commande));
            services.journal().consigner(new EvenementAcces(commande.locataire(), EvenementAcces.Nature.REAUTHENTIFICATION_REFUSEE,
                    Optional.of(commande.sujet()), Optional.of(commande.preuve().methode()), commande.preuve().origine(), ""));
            throw new ReauthentificationRefusee();
        }
    }

    private boolean parCompteLocal(ReauthentifierCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        Optional<RechercheCompteLocal.CompteTrouve> trouve = donnees.comptesLocaux().rechercher(commande.locataire(), commande.sujet())
                .filter(candidat -> candidat.compte().peutSAuthentifier(maintenant));
        if (trouve.isEmpty()) {
            services.hachage().verifierFactice(commande.preuve().motDePasse());
            return false;
        }
        return services.hachage().verifier(commande.preuve().motDePasse(), trouve.get().compte().etat().empreinte().orElseThrow());
    }

    /** Échec du compte local relu verrouillé, s'il peut encore s'authentifier (un délai imposé entre-temps l'emporte). */
    private boolean echecLocal(ReauthentifierCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        return donnees.comptesLocaux().rechercher(commande.locataire(), commande.sujet()).flatMap(trouve -> garde.comptesLocaux()
                .chargerPourModification(commande.locataire(), trouve.compte().utilisateur())
                .filter(compte -> compte.peutSAuthentifier(maintenant)).map(compte -> {
                    compte.enregistrerEchec(maintenant, trouve.parametres());
                    garde.comptesLocaux().enregistrer(compte);
                    return true;
                })).isPresent();
    }

    /** Échec du compte d'annuaire relu verrouillé, hors délai d'attente. */
    private boolean echecAnnuaire(ReauthentifierCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        return donnees.comptesAnnuaire().rechercher(commande.locataire(), commande.sujet()).flatMap(trouve -> garde.comptesAnnuaire()
                .chargerPourModification(commande.locataire(), trouve.utilisateur())
                .filter(compte -> !compte.estEnAttente(maintenant)).map(compte -> {
                    compte.enregistrerEchec(maintenant);
                    garde.comptesAnnuaire().enregistrer(compte);
                    return true;
                })).isPresent();
    }

    private boolean parAnnuaire(ReauthentifierCommande commande) {
        LocataireId locataire = commande.locataire();
        Instant maintenant = services.horloge().maintenant();
        Optional<ParametresAnnuaire.Configuration> configuration = donnees.annuaire().charger(locataire).active();
        boolean estDisponible = donnees.comptesAnnuaire().rechercher(locataire, commande.sujet())
                .filter(compte -> !compte.estEnAttente(maintenant)).isPresent();
        if (configuration.isEmpty() || !estDisponible) {
            return false;
        }
        return services.annuaire().authentifier(locataire, configuration.get(), commande.sujet(), commande.preuve().motDePasse())
                .isPresent();
    }
}
