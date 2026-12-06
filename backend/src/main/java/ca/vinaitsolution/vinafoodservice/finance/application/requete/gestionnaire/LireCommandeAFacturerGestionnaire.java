package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireCommandeAFacturerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeAFacturerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;

/**
 * Commande envoyée à facturer (VF-21), lue dans l'approvisionnement, avec le nom de son fournisseur et de son site, pour préremplir la
 * saisie ; une commande dont le site ou le fournisseur sort de la portée de {@code finance.controle.saisir} n'existe pas (404).
 */
public class LireCommandeAFacturerGestionnaire {

    private final CommandesFacturation commandes;
    private final FournisseursFacturation fournisseurs;
    private final SitesFinance sites;
    private final PorteeControle portee;

    public LireCommandeAFacturerGestionnaire(CommandesFacturation commandes, FournisseursFacturation fournisseurs, SitesFinance sites,
                                             PorteeControle portee) {
        this.commandes = commandes;
        this.fournisseurs = fournisseurs;
        this.sites = sites;
        this.portee = portee;
    }

    public Optional<CommandeAFacturerVue> traiter(LireCommandeAFacturerRequete requete) {
        PerimetreControle perimetre = portee.perimetre(PermissionControlePrix.SAISIR);
        return commandes.commande(requete.locataire(), requete.numero().strip())
                .filter(commande -> perimetre.couvre(new FournisseurId(commande.fournisseurId()), new SiteId(commande.siteId())))
                .map(commande -> new CommandeAFacturerVue(commande,
                        fournisseurs.nom(requete.locataire(), new FournisseurId(commande.fournisseurId())).orElse(""),
                        sites.site(requete.locataire(), new SiteId(commande.siteId())).map(SiteFinanceVue::nom).orElse("")));
    }
}
