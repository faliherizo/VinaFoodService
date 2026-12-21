package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AnnulerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.TransfertAnnule;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;

import java.util.Optional;

/**
 * Annule un transfert en transit (VF-58, EF-54 ; ADR 0185) : le site émetteur le rappelle, ou le site bénéficiaire le refuse à
 * l'arrivée, avec un motif. Dans la même unité de travail, les denrées reviennent à l'inventaire de l'émetteur (au coût de
 * l'expédition, chaque lot sorti retrouvant sa part), le transfert passe à « annulé » sur la version lue et {@link TransfertAnnule}
 * est publié ; aucune charge interne n'est inscrite. La saisie est tracée au journal des saisies (EF-62, ADR 0156).
 */
public class AnnulerTransfertGestionnaire {

    private final AccesTransferts acces;
    private final ValorisationTransferts valorisation;
    private final Services services;

    /** Horloge, unité de travail et publication des événements. */
    public record Services(Horloge horloge, UniteDeTravailFinance unite, PublicateurEvenements evenements) {
    }

    public AnnulerTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation, Services services) {
        this.acces = acces;
        this.valorisation = valorisation;
        this.services = services;
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable si aucun des deux sites n'est dans la
     *                                                                                          portée de {@code finance.transferer}
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee      sur {@code motif}, vide ou trop long
     * @throws ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide   si le transfert n'est pas en transit
     */
    @SaisieTracee(nature = "finance.transfert-annule", objet = {"transfert.valeur"})
    public VersionEnregistreeVue traiter(AnnulerTransfertCommande commande) {
        TransfertIntersite transfert = acces.exigerDeLUnDesSites(commande.locataire(), commande.transfert(), PermissionFinance.TRANSFERER);
        Motif motif = new Motif(commande.motif().orElse(""));
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        transfert.annuler(motif, modification);
        Acte acte = new Acte(modification.auteur(), modification.le());
        return services.unite().executer(() -> {
            valorisation.retourner(transfert, acte);
            acces.transferts().enregistrer(transfert, commande.versionLue(), Optional.empty());
            Itineraire itineraire = transfert.entete().itineraire();
            services.evenements().publier(new TransfertAnnule(transfert.locataire(), transfert.id().valeur(),
                    transfert.entete().numero().valeur(), new TransfertAnnule.Sites(itineraire.emetteur().valeur(),
                    itineraire.beneficiaire().valeur()), transfert.valeur(), acte.le()));
            return new VersionEnregistreeVue(transfert.revision().version().numero());
        });
    }
}
