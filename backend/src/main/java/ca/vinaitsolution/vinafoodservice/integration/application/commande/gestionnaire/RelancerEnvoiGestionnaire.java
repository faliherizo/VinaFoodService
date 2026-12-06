package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RelancerEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/**
 * Relance un envoi de bon abandonné (« Échec visible, rejouable ») : fonction administrative sur tout le tenant ; l'envoi repart pour un
 * cycle d'essais au prochain passage. Un envoi inconnu rend 404, un envoi qui n'est pas abandonné 409.
 */
public class RelancerEnvoiGestionnaire {

    private final EnvoiBonRepository envois;
    private final PorteeEchanges portee;
    private final Horloge horloge;

    public RelancerEnvoiGestionnaire(EnvoiBonRepository envois, PorteeEchanges portee, Horloge horloge) {
        this.envois = envois;
        this.portee = portee;
        this.horloge = horloge;
    }

    public void traiter(RelancerEnvoiCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        envois.enregistrer(envois.charger(commande.locataire(), commande.envoi()).orElseThrow(EnvoiIntrouvable::new)
                .relancer(horloge.maintenant()));
    }
}
