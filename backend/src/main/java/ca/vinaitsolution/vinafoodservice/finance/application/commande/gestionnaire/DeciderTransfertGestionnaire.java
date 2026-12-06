package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.DeciderTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;

import java.util.Optional;

/**
 * Approuve ou refuse un transfert au-delà du seuil (VF-23 ; maquette 19, annotation 1) : décision d'une autre personne que celle qui
 * l'a envoyé, détentrice de {@code finance.approuver} sur le site émetteur. L'approbation expédie dans la même unité de travail
 * (sortie d'inventaire au coût moyen du moment, valeur figée) ; le refus motivé ne touche à rien d'autre.
 */
public class DeciderTransfertGestionnaire {

    private final AccesTransferts acces;
    private final ValorisationTransferts valorisation;
    private final Services services;

    /** Horloge et unité de travail. */
    public record Services(Horloge horloge, UniteDeTravailFinance unite) {
    }

    public DeciderTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation, Services services) {
        this.acces = acces;
        this.valorisation = valorisation;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(DeciderTransfertCommande commande) {
        TransfertIntersite transfert = acces.exiger(commande.locataire(), commande.transfert(), PermissionFinance.APPROUVER,
                Itineraire::emetteur);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        if (!commande.decision().estApprobation()) {
            transfert.refuser(new Motif(commande.decision().motif().orElse("")), modification);
            acces.transferts().enregistrer(transfert, commande.versionLue(), Optional.empty());
            return new VersionEnregistreeVue(transfert.revision().version().numero());
        }
        transfert.approuver(modification);
        Acte acte = new Acte(modification.auteur(), modification.le());
        return services.unite().executer(() -> {
            transfert.expedier(valorisation.expedier(transfert, acte), acte.le());
            acces.transferts().enregistrer(transfert, commande.versionLue(), Optional.empty());
            return new VersionEnregistreeVue(transfert.revision().version().numero());
        });
    }
}
