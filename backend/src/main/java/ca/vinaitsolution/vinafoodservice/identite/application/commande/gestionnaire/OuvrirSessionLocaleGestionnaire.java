package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ConclureAuthentificationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal.CompteTrouve;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;

import java.time.Instant;
import java.util.Optional;

/**
 * Connexion par compte local (DV-4.3, DV-4.5, ADR 0039). Tout refus est le même {@link ConnexionRefusee} ; un compte introuvable ou
 * qui ne peut s'authentifier coûte une vérification factice, pour que le temps de réponse ne révèle rien. Argon2id (permis compris)
 * s'exécute AVANT l'unité de travail (API4) : ni le verrou du compte ni une connexion du pool ne sont tenus pendant l'attente d'un
 * permis ou le calcul. L'unité relit ensuite le compte verrouillé et consigne l'issue : des essais concurrents comptent chacun leur
 * échec (CA-3) ; elle rend son résultat au lieu de lever le refus, pour que l'échec consigné ne soit pas annulé avec elle. Un mot de
 * passe juste aboutit à la session ou au second facteur, selon l'adresse source (ADR 0045).
 */
public class OuvrirSessionLocaleGestionnaire {

    private final CodesLocataires codes;
    private final RechercheCompteLocal recherche;
    private final CompteLocalRepository comptes;
    private final Services services;

    /** Hachage, conclusion commune (session ou second facteur), journal des accès, unité de travail et horloge injectés. */
    public record Services(HachageMotDePasse hachage, ConclureAuthentificationGestionnaire conclusion, JournalAcces journal,
                           UniteDeTravail unite, Horloge horloge) {
    }

    /** Issue de la vérification faite hors transaction, et l'empreinte vérifiée. */
    private record Verification(EmpreinteMotDePasse empreinte, boolean estValide) {
    }

    public OuvrirSessionLocaleGestionnaire(CodesLocataires codes, RechercheCompteLocal recherche, CompteLocalRepository comptes,
                                           Services services) {
        this.codes = codes;
        this.recherche = recherche;
        this.comptes = comptes;
        this.services = services;
    }

    public IssueConnexionVue traiter(OuvrirSessionLocaleCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        Optional<LocataireId> locataire = codes.actifParCode(commande.organisation().valeur());
        Optional<CompteTrouve> trouve = locataire.flatMap(tenant -> recherche.rechercher(tenant, commande.identifiant()))
                .filter(candidat -> candidat.compte().peutSAuthentifier(maintenant));
        if (trouve.isEmpty()) {
            services.hachage().verifierFactice(commande.motDePasse());
            locataire.ifPresent(tenant -> refuser(tenant, commande, false));
            throw new ConnexionRefusee();
        }
        EmpreinteMotDePasse empreinte = trouve.get().compte().etat().empreinte().orElseThrow();
        boolean estValide = services.hachage().verifier(commande.motDePasse(), empreinte);
        CompteLocal compte = services.unite().executer(() -> consigner(trouve.get(), new Verification(empreinte, estValide)))
                .orElseThrow(() -> {
                    refuser(trouve.get().compte().locataire(), commande, true);
                    return new ConnexionRefusee();
                });
        return services.conclusion().traiter(new ConclureAuthentificationCommande(compte.locataire(), commande.identifiant(),
                new DefiSecondFacteur.Porteur(compte.utilisateur(), MethodeAuthentification.LOCALE, compte.etat().generation()),
                commande.origine()));
    }

    /**
     * Sous le verrou du compte, l'issue de la vérification faite hors transaction est consignée — si le compte n'a pas changé entre-temps
     * (mot de passe redéfini, délai d'attente imposé par un essai concurrent) ; sinon le refus n'est pas compté.
     */
    private Optional<CompteLocal> consigner(CompteTrouve trouve, Verification verification) {
        Instant maintenant = services.horloge().maintenant();
        Optional<CompteLocal> inchange = comptes.chargerPourModification(trouve.compte().locataire(), trouve.compte().utilisateur())
                .filter(compte -> compte.peutSAuthentifier(maintenant) && compte.etat().empreinte().equals(Optional.of(verification.empreinte())));
        if (inchange.isEmpty()) {
            return Optional.empty();
        }
        CompteLocal compte = inchange.get();
        if (!verification.estValide()) {
            compte.enregistrerEchec(maintenant, trouve.parametres());
            comptes.enregistrer(compte);
            return Optional.empty();
        }
        compte.enregistrerSucces();
        comptes.enregistrer(compte);
        return Optional.of(compte);
    }

    /** Refus journalisé ; le sujet n'est inscrit que pour un compte du tenant (un identifiant inconnu peut être un mot de passe). */
    private void refuser(LocataireId locataire, OuvrirSessionLocaleCommande commande, boolean estCompteConnu) {
        services.journal().consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE,
                Optional.of(commande.identifiant()).filter(identifiant -> estCompteConnu), Optional.of(MethodeAuthentification.LOCALE), commande.origine(), ""));
    }
}
