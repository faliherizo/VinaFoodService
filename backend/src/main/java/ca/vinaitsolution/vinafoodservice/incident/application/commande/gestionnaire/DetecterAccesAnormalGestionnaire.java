package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.FacteursDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;

import java.time.Instant;
import java.util.Optional;

/**
 * Détection d'accès anormal (ADR 0196) : au-delà du seuil de la règle du genre — échecs d'authentification d'un compte, ou exports
 * d'une personne — dans la fenêtre, un événement est signalé avec ses facteurs et ses rubriques préremplies, un seul par sujet, par
 * nature et par fenêtre ; son signalement est publié dans la même transaction. La détection n'agit jamais sur le compte.
 */
public class DetecterAccesAnormalGestionnaire {

    private final Registres registres;
    private final ActiviteAcces activite;
    private final Services services;

    /** Événements et règles du tenant. */
    public record Registres(EvenementSecuriteRepository evenements, ParametresDetectionRepository parametres) {
    }

    /** Horloge, identifiants, publication, règles de la plateforme. */
    public record Services(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur,
                           ParametresDetection.Reglages parDefaut) {
    }

    public DetecterAccesAnormalGestionnaire(Registres registres, ActiviteAcces activite, Services services) {
        this.registres = registres;
        this.activite = activite;
        this.services = services;
    }

    public Optional<EvenementSecuriteId> traiter(DetecterAccesAnormalCommande commande) {
        RegleDetection regle = registres.parametres().charger(commande.locataire()).map(ParametresDetection::reglages)
                .orElse(services.parDefaut()).regle(commande.genre());
        NatureEvenement nature = NatureEvenement.pour(commande.genre());
        Instant maintenant = services.horloge().maintenant();
        Instant depuis = maintenant.minus(regle.fenetre());
        ActiviteAcces.Constat constat = activite.constater(commande.locataire(), commande.sujet(), commande.genre(), depuis);
        if (!regle.estDepassee(constat.nombre())
                || registres.evenements().existeOuvertPour(commande.locataire(), commande.sujet(), nature, depuis)) {
            return Optional.empty();
        }
        FacteursDetection facteurs = new FacteursDetection(constat.nombre(), regle);
        EvenementSecurite evenement = EvenementSecurite.signaler(new EvenementSecurite.Origine(new EvenementSecuriteId(services.generateur()
                .nouveau()), commande.locataire(), nature, commande.sujet(), maintenant, Optional.of(facteurs)),
                rubriques(nature, commande.sujet(), facteurs, new Rubriques.Periode(constat.premiere().orElse(depuis), maintenant)));
        registres.evenements().ajouter(evenement);
        services.publicateur().publier(new EvenementSecuriteSignale(commande.locataire(), evenement.origine().id().valeur()));
        return Optional.of(evenement.origine().id());
    }

    /**
     * Rubriques préremplies : sujet technique et nombres seulement. Les personnes concernées restent à établir par l'enquête (0) : la
     * détection ne sait pas si des renseignements ont été atteints.
     */
    private static Rubriques rubriques(NatureEvenement nature, String sujet, FacteursDetection facteurs, Rubriques.Periode periode) {
        boolean estEchec = nature == NatureEvenement.ECHECS_AUTHENTIFICATION_REPETES;
        String constat = (estEchec ? " échecs d'authentification du compte " : " exports de données par l'utilisateur ") + sujet;
        return new Rubriques(estEchec ? "Accès au compte " + sujet + " ; renseignements atteints à établir."
                : "Données exportées par " + sujet + " ; contenu des fichiers à établir.",
                "Détection automatique : " + facteurs.nombre() + constat + " en " + facteurs.regle().fenetre().toMinutes()
                        + " minutes (seuil : " + facteurs.regle().seuil() + "). Cause à établir par l'enquête.",
                periode, periode.fin(), new Rubriques.Personnes(0, 0),
                "Signalement immédiat aux destinataires désignés ; enquête à entreprendre ; mesures à documenter.");
    }
}
