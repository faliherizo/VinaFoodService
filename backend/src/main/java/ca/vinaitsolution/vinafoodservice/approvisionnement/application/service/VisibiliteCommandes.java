package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ce qu'un utilisateur lit des commandes (ADR 0101, 0139, 0122) : un utilisateur rattaché à un fournisseur ne voit que les commandes
 * envoyées qui lui sont adressées, quel qu'en soit le site ; les autres, les commandes des sites où {@code approvisionnement.lire}
 * vaut pour eux. Une commande invisible est introuvable (404).
 */
public record VisibiliteCommandes(PorteeUtilisateur portee) {

    private static final String LIRE = PermissionApprovisionnement.LIRE.code();

    public boolean voit(CommandeDetailVue commande) {
        Optional<String> fournisseur = portee.fournisseurRattache();
        if (fournisseur.isPresent()) {
            return commande.commande().destination().fournisseurId().toString().equals(fournisseur.get())
                    && EtatCommandeFournisseur.ENVOYEE.name().equals(commande.etat());
        }
        return portee.autorise(LIRE, commande.commande().destination().siteId().toString());
    }

    public CriteresCommandes criteres(CriteresCommandes.Filtres filtres) {
        Optional<FournisseurId> rattache = portee.fournisseurRattache().map(UUID::fromString).map(FournisseurId::new);
        return new CriteresCommandes(filtres, portee.installationsAutorisees(LIRE)
                .map(sites -> sites.stream().map(SiteId::new).collect(Collectors.toSet())), rattache);
    }
}
