package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RelancerEnvoiComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/**
 * Relance un envoi comptable abandonné, par exemple après l'ajout de la correspondance qui manquait : fonction administrative sur tout
 * le tenant ; l'envoi repart pour un cycle d'essais au prochain passage. Inconnu : 404 ; pas abandonné : 409.
 */
public class RelancerEnvoiComptableGestionnaire {

    private final EnvoiComptableRepository envois;
    private final PorteeEchanges portee;
    private final Horloge horloge;

    public RelancerEnvoiComptableGestionnaire(EnvoiComptableRepository envois, PorteeEchanges portee, Horloge horloge) {
        this.envois = envois;
        this.portee = portee;
        this.horloge = horloge;
    }

    public void traiter(RelancerEnvoiComptableCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        envois.enregistrer(envois.charger(commande.locataire(), commande.envoi()).orElseThrow(EnvoiComptableIntrouvable::new)
                .relancer(horloge.maintenant()));
    }
}
