package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.FaireAvancerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;

/**
 * Fait avancer une demande de crédit ou de charge sur la version lue (VF-21 ; ADR 0147) : émission ({@code finance.controle.emettre},
 * événement publié dans la même unité de travail ; au-delà du seuil de double contrôle, par une autre personne que celle qui l'a
 * préparée), réponse du fournisseur et règlement ({@code finance.controle.saisir}). Une demande hors de la portée de la permission
 * n'existe pas pour l'appelant (404).
 */
public class FaireAvancerDemandeGestionnaire {

    public static final String REPONSE_INVALIDE = "finance.demande.reponse-invalide";

    private final DemandeAjustementRepository demandes;
    private final ParametresControleRepository parametres;
    private final Services services;

    /** Portée, horloge, unité de travail et publication des événements. */
    public record Services(PorteeControle portee, Horloge horloge, UniteDeTravailFinance unite, PublicateurEvenements evenements) {
    }

    public FaireAvancerDemandeGestionnaire(DemandeAjustementRepository demandes, ParametresControleRepository parametres,
                                           Services services) {
        this.demandes = demandes;
        this.parametres = parametres;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(FaireAvancerDemandeCommande commande) {
        FaireAvancerDemandeCommande.Transition transition = commande.transition();
        PermissionControlePrix permission = transition.etape() == FaireAvancerDemandeCommande.Etape.EMETTRE
                ? PermissionControlePrix.EMETTRE : PermissionControlePrix.SAISIR;
        PerimetreControle perimetre = services.portee().perimetre(permission);
        DemandeAjustement demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(trouvee -> perimetre.couvre(trouvee.entete().origine().fournisseur(), trouvee.entete().origine().site()))
                .filter(trouvee -> perimetre.nature() != PerimetreControle.Nature.FOURNISSEUR || trouvee.etat() != EtatAjustement.BROUILLON)
                .orElseThrow(DemandeIntrouvable::new);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        return switch (transition.etape()) {
            case EMETTRE -> emettre(demande, commande, modification);
            case REPONDRE -> {
                boolean estAcceptee = transition.acceptee().orElseThrow(() -> ValidationEchouee.surLeChamp("acceptee", REPONSE_INVALIDE));
                demande.consignerReponse(estAcceptee, transition.motif().filter(texte -> !texte.isBlank()).map(Justification::new),
                        modification);
                yield enregistrer(demande, commande);
            }
            case REGLER -> {
                demande.regler(modification);
                yield enregistrer(demande, commande);
            }
        };
    }

    private VersionEnregistreeVue emettre(DemandeAjustement demande, FaireAvancerDemandeCommande commande, Modification modification) {
        ParametresControle courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresControle.parDefaut(commande.locataire()));
        EvenementDomaine evenement = demande.emettre(modification, courants.seuil());
        return services.unite().executer(() -> {
            VersionEnregistreeVue version = enregistrer(demande, commande);
            services.evenements().publier(evenement);
            return version;
        });
    }

    private VersionEnregistreeVue enregistrer(DemandeAjustement demande, FaireAvancerDemandeCommande commande) {
        demandes.enregistrer(demande, commande.versionLue());
        return new VersionEnregistreeVue(demande.revision().version().numero());
    }
}
