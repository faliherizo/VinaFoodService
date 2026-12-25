package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.RenvoyerBonCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.ServicesCycle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeRenvoye;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

import java.util.Optional;
import java.util.Set;

/**
 * Renvoie le bon en échec d'envoi (VF-92, EF-37 ; ADR 0206) : une personne qui valide les commandes du site lève l'échec, et
 * {@link BonDeCommandeRenvoye} renvoie, dans la même unité de travail, sur les seuls canaux en échec (nouvel avis au courriel du canal,
 * relance de l'envoi par API).
 */
public class RenvoyerBonGestionnaire {

    private final AccesCommandes acces;
    private final ServicesCycle services;

    public RenvoyerBonGestionnaire(AccesCommandes acces, ServicesCycle services) {
        this.acces = acces;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(RenvoyerBonCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.VALIDER);
        Set<CanalEnvoi> canaux = trouvee.renvoyer(new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        return services.unite().executer(() -> {
            acces.commandes().enregistrer(trouvee, commande.versionLue());
            Optional<String> courriel = canaux.contains(CanalEnvoi.COURRIEL) ? services.courriel(commande.locataire(), trouvee) : Optional.empty();
            services.diffusion().publicateur().publier(new BonDeCommandeRenvoye(commande.locataire(), trouvee.id().valeur(),
                    trouvee.cycle().avenant(), courriel, canaux.contains(CanalEnvoi.API)));
            return new VersionEnregistreeVue(trouvee.revision().version().numero());
        });
    }
}
