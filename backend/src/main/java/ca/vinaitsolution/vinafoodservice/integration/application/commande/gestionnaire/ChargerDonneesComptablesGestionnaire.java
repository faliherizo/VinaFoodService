package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.commande.ChargerDonneesComptablesCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.mappeur.EchangesComptablesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ImportComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteComptableNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ConnecteurComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

/**
 * Charge à la demande une donnée comptable (« Charger maintenant », et rejeu d'un chargement aux lignes en quarantaine une fois les
 * correspondances corrigées) : fonction administrative sur tout le tenant ; le connecteur doit être actif et assurer cette donnée
 * (422 sinon). Complet, il relit tout l'échange : une ligne en quarantaine que le système comptable n'a pas modifiée est reprise
 * (ADR 0169). Les lignes déjà importées ne sont pas réécrites. Le chargement est rendu, réussi ou échoué.
 */
public class ChargerDonneesComptablesGestionnaire {

    private final ConnecteurComptableRepository connecteurs;
    private final ImportComptable importation;
    private final PorteeEchanges portee;

    public ChargerDonneesComptablesGestionnaire(ConnecteurComptableRepository connecteurs, ImportComptable importation,
                                                PorteeEchanges portee) {
        this.connecteurs = connecteurs;
        this.importation = importation;
        this.portee = portee;
    }

    public ChargementComptableVue traiter(ChargerDonneesComptablesCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        TypeChargement type = EchangesComptablesMappeur.typeChargement(commande.type());
        ConnecteurComptable connecteur = connecteurs.charger(commande.locataire()).orElseThrow(ConnecteurComptableIntrouvable::new);
        if (!connecteur.assure(type.capacite())) {
            throw new CapaciteComptableNonOfferte();
        }
        ImportComptable.Lecture lecture = commande.complet() ? ImportComptable.Lecture.COMPLETE : ImportComptable.Lecture.DEPUIS_DERNIER_SUCCES;
        return EchangesComptablesMappeur.chargement(importation.charger(connecteur, type, Declenchement.MANUEL, lecture));
    }
}
