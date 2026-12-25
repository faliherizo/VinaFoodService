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
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DecisionFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;

import java.util.function.Supplier;

/**
 * Fait avancer une demande de crédit ou de charge sur la version lue (VF-21 ; ADR 0147) : émission ({@code finance.controle.emettre},
 * événement publié dans la même unité de travail ; au-delà du seuil de double contrôle, par une autre personne que celle qui l'a
 * préparée), réponse du fournisseur et règlement ({@code finance.controle.saisir}). La réponse admet aussi
 * {@code finance.controle.repondre} (VF-46 ; ADR 0174) : son canal est déduit de la portée résolue — portail pour un appelant rattaché
 * à un fournisseur, consignation sinon —, doit être admis par les paramètres du tenant, et l'événement de la réponse est publié. Une
 * demande hors de la portée de la permission n'existe pas pour l'appelant (404).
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
        FaireAvancerDemandeCommande.Etape etape = commande.transition().etape();
        PerimetreControle perimetre = services.portee().perimetre(permissionDe(etape));
        DemandeAjustement demande = charger(commande, perimetre);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        return switch (etape) {
            case EMETTRE -> publier(demande, commande, () -> demande.emettre(modification, parametresDe(commande).seuil()));
            case REPONDRE -> repondre(demande, commande, CanalRepondant.de(perimetre), modification);
            case REGLER -> {
                demande.regler(modification);
                yield enregistrer(demande, commande);
            }
        };
    }

    /** La réponse se donne comme fournisseur ({@code repondre}) si la permission est détenue, sinon se consigne ({@code saisir}). */
    private PermissionControlePrix permissionDe(FaireAvancerDemandeCommande.Etape etape) {
        return switch (etape) {
            case EMETTRE -> PermissionControlePrix.EMETTRE;
            case REPONDRE -> services.portee().detient(PermissionControlePrix.REPONDRE) ? PermissionControlePrix.REPONDRE
                    : PermissionControlePrix.SAISIR;
            case REGLER -> PermissionControlePrix.SAISIR;
        };
    }

    private DemandeAjustement charger(FaireAvancerDemandeCommande commande, PerimetreControle perimetre) {
        return demandes.charger(commande.locataire(), commande.demande())
                .filter(trouvee -> perimetre.couvre(trouvee.entete().origine().fournisseur(), trouvee.entete().origine().site()))
                .filter(trouvee -> perimetre.nature() != PerimetreControle.Nature.FOURNISSEUR || trouvee.etat() != EtatAjustement.BROUILLON)
                .orElseThrow(DemandeIntrouvable::new);
    }

    private VersionEnregistreeVue repondre(DemandeAjustement demande, FaireAvancerDemandeCommande commande, CanalRepondant canal,
                                           Modification modification) {
        FaireAvancerDemandeCommande.Transition transition = commande.transition();
        boolean estAcceptee = transition.acceptee().orElseThrow(() -> ValidationEchouee.surLeChamp("acceptee", REPONSE_INVALIDE));
        parametresDe(commande).reponseDemandes().exigerPermis(canal);
        DecisionFournisseur decision = new DecisionFournisseur(estAcceptee, transition.montantAccepte(),
                transition.motif().filter(texte -> !texte.isBlank()).map(Justification::new));
        return publier(demande, commande, () -> demande.consignerReponse(decision, canal, modification));
    }

    private ParametresControle parametresDe(FaireAvancerDemandeCommande commande) {
        return parametres.charger(commande.locataire()).orElseGet(() -> ParametresControle.parDefaut(commande.locataire()));
    }

    /** La transition, l'écriture et la publication de son événement forment une seule unité de travail. */
    private VersionEnregistreeVue publier(DemandeAjustement demande, FaireAvancerDemandeCommande commande,
                                          Supplier<EvenementDomaine> transition) {
        EvenementDomaine evenement = transition.get();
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
