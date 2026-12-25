package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AnnulerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.ServicesCycle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.CommandeAnnulee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAnnulation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Annule une commande avec un motif (VF-92, EF-36, EF-37 ; ADR 0206), avant toute réception : une personne qui valide les commandes
 * du site. L'annulation d'une commande émise annonce {@link CommandeAnnulee} dans la même unité de travail : avis au fournisseur, et
 * libération de l'engagement par la finance après la validation.
 */
public class AnnulerCommandeGestionnaire {

    private final AccesCommandes acces;
    private final ReceptionRepository receptions;
    private final ServicesCycle services;

    public AnnulerCommandeGestionnaire(AccesCommandes acces, ReceptionRepository receptions, ServicesCycle services) {
        this.acces = acces;
        this.receptions = receptions;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(AnnulerCommandeCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.VALIDER);
        MotifAnnulation motif = new MotifAnnulation(commande.motif().orElse(null));
        boolean receptionCommencee = receptions.charger(commande.locataire(), commande.commande()).isPresent();
        boolean etaitEmise = trouvee.annuler(motif, new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()),
                receptionCommencee);
        return services.unite().executer(() -> {
            acces.commandes().enregistrer(trouvee, commande.versionLue());
            if (etaitEmise) {
                services.diffusion().publicateur().publier(new CommandeAnnulee(commande.locataire(), trouvee.id().valeur(),
                        services.identifiants().nouveau(), services.courriel(commande.locataire(), trouvee)));
            }
            return new VersionEnregistreeVue(trouvee.revision().version().numero());
        });
    }
}
