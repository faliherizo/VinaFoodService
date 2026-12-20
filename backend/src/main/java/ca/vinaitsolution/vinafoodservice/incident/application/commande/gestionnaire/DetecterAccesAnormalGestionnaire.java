package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ActiviteConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;

import java.time.Instant;
import java.util.Optional;

/**
 * Détection d'accès anormal (ST-12 a, règles 1 à 3) : au-delà du seuil de démasquages d'un acteur dans la fenêtre, un événement est
 * signalé, rubriques préremplies, un seul par acteur et par fenêtre ; son signalement est publié dans la même transaction.
 */
public class DetecterAccesAnormalGestionnaire {

    static final String DEMASQUAGE = "DEMASQUAGE_IDENTIFIANT";

    private final Registres registres;
    private final ActiviteConsultations activite;
    private final Services services;

    /** Événements et seuils du tenant. */
    public record Registres(EvenementSecuriteRepository evenements, SeuilsDetectionRepository seuils) {
    }

    /** Horloge, identifiants, publication, seuils de la plateforme. */
    public record Services(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur, SeuilsDetection parDefaut) {
    }

    public DetecterAccesAnormalGestionnaire(Registres registres, ActiviteConsultations activite, Services services) {
        this.registres = registres;
        this.activite = activite;
        this.services = services;
    }

    public Optional<EvenementSecuriteId> traiter(DetecterAccesAnormalCommande commande) {
        if (!DEMASQUAGE.equals(commande.nature())) {
            return Optional.empty();
        }
        SeuilsDetection seuils = registres.seuils().charger(commande.locataire()).orElse(services.parDefaut());
        Instant maintenant = services.horloge().maintenant();
        Instant depuis = maintenant.minus(seuils.fenetre());
        ActiviteActeurVue constatee = activite.activite(commande.locataire(), commande.acteur(), DEMASQUAGE, depuis);
        if (constatee.consultations() <= seuils.seuil() || registres.evenements().existeOuvertPour(commande.locataire(), commande.acteur(), depuis)) {
            return Optional.empty();
        }
        EvenementSecurite evenement = EvenementSecurite.signaler(new EvenementSecurite.Origine(new EvenementSecuriteId(services.generateur()
                .nouveau()), commande.locataire(), NatureEvenement.ACCES_ANORMAL, commande.acteur(), maintenant),
                rubriques(commande.acteur(), constatee, seuils, new Rubriques.Periode(constatee.premiere().orElse(depuis), maintenant)));
        registres.evenements().ajouter(evenement);
        services.publicateur().publier(new EvenementSecuriteSignale(commande.locataire(), evenement.origine().id().valeur()));
        return Optional.of(evenement.origine().id());
    }

    /** Rubriques préremplies : identifiants internes et nombres seulement (aucun nom, aucune valeur d'identifiant). */
    private static Rubriques rubriques(String acteur, ActiviteActeurVue constatee, SeuilsDetection seuils, Rubriques.Periode periode) {
        return new Rubriques("Identifiants de personnes (valeurs démasquées) de " + constatee.personnes() + " dossiers du tenant.",
                "Détection automatique : l'utilisateur " + acteur + " a effectué " + constatee.consultations() + " démasquages en "
                        + seuils.fenetre().toMinutes() + " minutes (seuil : " + seuils.seuil() + "). Cause à établir par l'enquête.",
                periode, periode.fin(), new Rubriques.Personnes(constatee.personnes(), constatee.personnes()),
                "Signalement immédiat aux destinataires désignés ; enquête à entreprendre ; mesures à documenter.");
    }
}
