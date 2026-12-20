package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ModifierDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureBesoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;

import java.util.Optional;

/**
 * Le résident modifie sa demande encore en examen, ou répond à une demande de précision : la demande d'une autre personne est
 * inconnue (404) ; une demande décidée ne se modifie plus (409) ; le besoin est revalidé au délai minimal, à l'heure du site, et
 * l'adresse d'avis remplacée ou retirée (ADR 0171).
 */
public class ModifierDemandeGestionnaire {

    private final DemandeTraiteurRepository demandes;
    private final SitesTraiteur sites;
    private final LectureBesoin lecture;
    private final Horloge horloge;

    public ModifierDemandeGestionnaire(DemandeTraiteurRepository demandes, SitesTraiteur sites, LectureBesoin lecture, Horloge horloge) {
        this.demandes = demandes;
        this.sites = sites;
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public void traiter(ModifierDemandeCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> lue.estDemandeePar(commande.demandeur())).orElseThrow(DemandeIntrouvable::new);
        if (!demande.etat().estModifiable()) {
            throw new TransitionInvalide();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Besoin> besoin = lecture.lire(commande.locataire(), commande.besoin(),
                sites.site(commande.locataire(), demande.identite().site()), erreurs);
        Optional<Optional<CourrielAvis>> avis = lecture.avis(commande.locataire(), commande.avis(), erreurs);
        erreurs.verifier();
        demande.modifier(besoin.orElseThrow(), horloge.maintenant());
        demande.definirAvis(avis.orElseThrow());
        demandes.enregistrer(demande);
    }
}
