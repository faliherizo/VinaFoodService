package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.TirerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/**
 * Tire à la demande la liste de prix d'un fournisseur (EF-09) : fonction administrative sur tout le tenant ; le connecteur doit exister
 * (404) et assurer le tirage des prix (422). L'issue, réussie ou non, est rendue et consignée au journal ; le chargement suit le même
 * contrôle qu'un fichier (VF-03).
 */
public class TirerListePrixGestionnaire {

    private final ConnecteurRepository connecteurs;
    private final TirageListesPrix tirage;
    private final PorteeEchanges portee;

    public TirerListePrixGestionnaire(ConnecteurRepository connecteurs, TirageListesPrix tirage, PorteeEchanges portee) {
        this.connecteurs = connecteurs;
        this.tirage = tirage;
        this.portee = portee;
    }

    public ResultatEchangeVue traiter(TirerListePrixCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        Connecteur connecteur = connecteurs.charger(commande.locataire(), commande.fournisseur()).orElseThrow(ConnecteurIntrouvable::new);
        if (!connecteur.assure(Capacite.PRIX)) {
            throw new CapaciteNonOfferte();
        }
        return tirage.tirer(connecteur, commande.auteur());
    }
}
