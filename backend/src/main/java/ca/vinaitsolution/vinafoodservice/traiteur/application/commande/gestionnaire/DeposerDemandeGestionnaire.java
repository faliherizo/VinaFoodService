package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeposerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureBesoin;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Optional;

/**
 * Dépôt d'une demande de traiteur par un résident (EF-57) : un site ouvert où il peut demander, un besoin valide au délai minimal du
 * tenant, une adresse d'avis consentie si le canal est actif (ADR 0171) ; toutes les erreurs par champ, puis la demande soumise à
 * l'examen du chef.
 */
public class DeposerDemandeGestionnaire {

    static final String SITE_INCONNU = "traiteur.demande.site-inconnu";

    private final DemandeTraiteurRepository demandes;
    private final PorteeTraiteur portee;
    private final LectureBesoin lecture;
    private final EnvironnementTraiteur environnement;

    public DeposerDemandeGestionnaire(DemandeTraiteurRepository demandes, PorteeTraiteur portee, LectureBesoin lecture,
                                      EnvironnementTraiteur environnement) {
        this.demandes = demandes;
        this.portee = portee;
        this.lecture = lecture;
        this.environnement = environnement;
    }

    public DemandeId traiter(DeposerDemandeCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteTraiteurVue> site = portee.site(commande.locataire(), commande.siteId(), PermissionTraiteur.DEMANDER)
                .filter(SiteTraiteurVue::estOuvert);
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        Optional<Besoin> besoin = lecture.lire(commande.locataire(), commande.besoin(), site, erreurs);
        Optional<Optional<CourrielAvis>> avis = lecture.avis(commande.locataire(), commande.avis(), erreurs);
        erreurs.verifier();
        DemandeTraiteur demande = DemandeTraiteur.deposer(new DemandeTraiteur.Identite(new DemandeId(environnement.generateur().nouveau()),
                commande.locataire(), new SiteId(site.orElseThrow().id()), commande.demandeur()), besoin.orElseThrow(),
                environnement.horloge().maintenant());
        demande.definirAvis(avis.orElseThrow());
        demandes.enregistrer(demande);
        return demande.identite().id();
    }
}
