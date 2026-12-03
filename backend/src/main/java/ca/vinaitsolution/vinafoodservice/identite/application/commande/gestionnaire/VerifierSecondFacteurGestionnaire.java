package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.VerifierSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeSecondFacteurInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.DefiInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import java.time.Instant;
import java.util.Optional;

/**
 * Second facteur de la connexion (EF-33, ADR 0045) : le défi (haché, 5 min, 5 essais, usage unique) et le second facteur sont relus
 * verrouillés ; un code TOTP n'est accepté que pour le pas courant ± 1 et jamais deux fois ; un code de secours ne sert qu'une fois.
 * Un code faux compte un essai du défi et un échec du second facteur (délai progressif au-delà de 5), et l'unité de travail le
 * consigne avant le refus. La session n'est émise qu'ici, avec {@code amr = [pwd, otp]}.
 */
public class VerifierSecondFacteurGestionnaire {

    private final Donnees donnees;
    private final Services services;

    /** Défis, seconds facteurs et utilisateurs du tenant. */
    public record Donnees(DefiSecondFacteurRepository defis, SecondFacteurRepository facteurs, UtilisateurRepository utilisateurs) {
    }

    /** Empreinte du défi, codes de secours, calcul TOTP et déchiffrement du secret. */
    public record Cryptographie(GenerateurJetonReinitialisation jetons, GenerateurSecondFacteur secours, CalculTotp totp,
                                ChiffrementSecondFacteur chiffrement) {
    }

    /** Codes d'organisation, cryptographie, conclusion commune (émission), journal, unité de travail et horloge. */
    public record Services(CodesLocataires codes, Cryptographie cryptographie, ConclureAuthentificationGestionnaire conclusion,
                           JournalAcces journal, UniteDeTravail unite, Horloge horloge) {
    }

    /** Issue consignée sous verrou : le porteur du défi relevé, ou celui d'un code faux, ou rien (défi invalide). */
    private record Issue(Optional<DefiSecondFacteur.Porteur> porteur, boolean estReussie) {

        static final Issue DEFI_INVALIDE = new Issue(Optional.empty(), false);
    }

    public VerifierSecondFacteurGestionnaire(Donnees donnees, Services services) {
        this.donnees = donnees;
        this.services = services;
    }

    public SessionLocaleVue traiter(VerifierSecondFacteurCommande commande) {
        LocataireId locataire = services.codes().actifParCode(commande.organisation().valeur()).orElseThrow(DefiInvalide::new);
        String empreinte = services.cryptographie().jetons().empreinte(jeton(commande.defi()));
        Issue issue = services.unite().executer(() -> verifier(locataire, empreinte, commande.code()));
        DefiSecondFacteur.Porteur porteur = issue.porteur().orElseThrow(DefiInvalide::new);
        Utilisateur utilisateur = donnees.utilisateurs().charger(locataire, porteur.utilisateur()).filter(Utilisateur::estActif)
                .orElseThrow(DefiInvalide::new);
        EvenementAcces.Nature nature = issue.estReussie() ? EvenementAcces.Nature.SECOND_FACTEUR_REUSSI
                : EvenementAcces.Nature.SECOND_FACTEUR_REFUSE;
        services.journal().consigner(new EvenementAcces(locataire, nature, Optional.of(utilisateur.identite().sujet()),
                Optional.of(porteur.methode()), commande.origine(), ""));
        if (!issue.estReussie()) {
            throw new CodeSecondFacteurInvalide();
        }
        return services.conclusion().emettre(locataire, utilisateur.identite().sujet(),
                new AuthentificationSession(porteur.methode(), porteur.generation(), true), services.horloge().maintenant());
    }

    private static JetonReinitialisation jeton(String defi) {
        try {
            return new JetonReinitialisation(defi);
        } catch (ValidationEchouee illisible) {
            throw new DefiInvalide();
        }
    }

    private Issue verifier(LocataireId locataire, String empreinte, CodeVerification code) {
        Instant maintenant = services.horloge().maintenant();
        Optional<DefiSecondFacteur> lu = donnees.defis().chargerPourModification(locataire, empreinte);
        Optional<DefiSecondFacteur> defi = lu.filter(candidat -> candidat.estValable(maintenant));
        Optional<SecondFacteur> facteur = defi.flatMap(trouve -> donnees.facteurs()
                .chargerPourModification(locataire, trouve.porteur().utilisateur()).filter(candidat -> candidat.etat().estActif()));
        if (facteur.isEmpty()) {
            lu.ifPresent(trouve -> donnees.defis().supprimer(locataire, empreinte));
            return Issue.DEFI_INVALIDE;
        }
        boolean estJuste = evaluer(facteur.get(), code, maintenant);
        donnees.facteurs().enregistrer(facteur.get());
        DefiSecondFacteur apres = defi.get().apresUnEssai();
        if (estJuste || !apres.estValable(maintenant)) {
            donnees.defis().supprimer(locataire, empreinte);
        } else {
            donnees.defis().enregistrer(apres);
        }
        return new Issue(Optional.of(defi.get().porteur()), estJuste);
    }

    /** Code TOTP, ou code de secours consommé ; pendant le délai d'attente, tout code est refusé sans être évalué. */
    private boolean evaluer(SecondFacteur facteur, CodeVerification code, Instant maintenant) {
        if (code.estTotp()) {
            SecretTotp secret = services.cryptographie().chiffrement().dechiffrer(facteur.locataire(), facteur.utilisateur(),
                    facteur.secret());
            return facteur.verifier(code.reveler(), maintenant, pas -> services.cryptographie().totp().code(secret, pas));
        }
        boolean estConsomme = !facteur.estEnAttente(maintenant) && donnees.facteurs().consommerCodeSecours(facteur.locataire(),
                facteur.utilisateur(), services.cryptographie().secours().empreinte(code.reveler()));
        if (estConsomme) {
            facteur.reussirParCodeDeSecours();
        } else {
            facteur.echouerParCodeDeSecours(maintenant);
        }
        return estConsomme;
    }
}
