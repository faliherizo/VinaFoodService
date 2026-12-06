package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RetirerCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.mappeur.EchangesComptablesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/**
 * Retire la correspondance d'un code comptable (VF-27) : fonction administrative sur tout le tenant ; 404 si elle n'existe pas. Les
 * lignes qui portent ce code iront en quarantaine. Consigné au journal de configuration.
 */
public class RetirerCorrespondanceComptableGestionnaire {

    private final CorrespondanceRepository correspondances;
    private final PorteeEchanges portee;

    public RetirerCorrespondanceComptableGestionnaire(CorrespondanceRepository correspondances, PorteeEchanges portee) {
        this.correspondances = correspondances;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "integration.correspondance.retirer", objet = "code")
    public void traiter(RetirerCorrespondanceComptableCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        if (!correspondances.retirer(commande.locataire(), EchangesComptablesMappeur.typeCorrespondance(commande.type()),
                new CodeExterne(commande.code()))) {
            throw new CorrespondanceIntrouvable();
        }
    }
}
