package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RenouvelerSessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;

import java.util.Optional;

/**
 * Renouvellement d'une session encore valide (B.8.3, ASVS V3.3.2) : le client le demande seulement s'il y a eu activité ; le
 * nouveau jeton garde la méthode, la génération en vigueur, le second facteur et l'instant d'authentification d'origine, et expire au
 * plus tôt du délai d'inactivité et de la durée absolue. Refusé au-delà de la durée absolue du tenant, si le compte, l'utilisateur ou
 * le mode n'est plus actif, ou — pour une session ouverte sans second facteur — si la demande vient d'hors du réseau de
 * l'établissement (ADR 0045) : la personne s'authentifie de nouveau.
 */
public class RenouvelerSessionLocaleGestionnaire {

    private final Recherches recherches;
    private final PlageReseauRepository plages;
    private final ParametresSessionRepository sessions;
    private final Emission emission;

    /** Comptes encore valables, de l'une ou l'autre méthode. */
    public record Recherches(RechercheCompteLocal locale, RechercheCompteAnnuaire annuaire) {
    }

    /** Émission du jeton et horloge. */
    public record Emission(EmetteurSessionLocale emetteur, Horloge horloge) {
    }

    public RenouvelerSessionLocaleGestionnaire(Recherches recherches, PlageReseauRepository plages, ParametresSessionRepository sessions,
                                               Emission emission) {
        this.recherches = recherches;
        this.plages = plages;
        this.sessions = sessions;
        this.emission = emission;
    }

    public SessionLocaleVue traiter(RenouvelerSessionLocaleCommande commande) {
        if (!commande.avecSecondFacteur()
                && PolitiqueSecondFacteur.estExige(commande.origine(), plages.plages(commande.locataire()))) {
            throw new ConnexionRefusee();
        }
        int generation = generation(commande).orElseThrow(ConnexionRefusee::new);
        PeriodeSession periode = sessions.charger(commande.locataire())
                .orElseGet(() -> ParametresSession.parDefaut(commande.locataire())).periode(commande.authentifieLe());
        if (periode.depasseLaDureeDuTenant(emission.horloge().maintenant())) {
            throw new ConnexionRefusee();
        }
        return emission.emetteur().emettre(commande.locataire(), commande.sujet(),
                new AuthentificationSession(commande.methode(), generation, commande.avecSecondFacteur()), periode);
    }

    private Optional<Integer> generation(RenouvelerSessionLocaleCommande commande) {
        return commande.methode() == MethodeAuthentification.ANNUAIRE
                ? recherches.annuaire().rechercher(commande.locataire(), commande.sujet()).map(compte -> compte.etat().generation())
                : recherches.locale().rechercher(commande.locataire(), commande.sujet()).map(trouve -> trouve.compte().etat().generation());
    }
}
