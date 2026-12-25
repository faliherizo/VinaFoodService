package ca.vinaitsolution.vinafoodservice.notification.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SortEnvoisCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.port.SuiviAvisAdresses;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.AvisEnEchecVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Couche anticorruption vers le port publié de l'approvisionnement (VF-92, ADR 0206) : l'échec définitif d'un avis de bon ou
 * d'avenant est l'échec de l'envoi par courriel de la commande référencée ; les autres types ne sont pas suivis.
 */
@Component
public class SuiviAvisAdressesAdaptateur implements SuiviAvisAdresses {

    private static final Set<String> AVIS_DE_BON = Set.of(TypeNotification.BON_DE_COMMANDE.name(),
            TypeNotification.AVENANT_DE_COMMANDE.name());

    private final SortEnvoisCommandes sorts;

    public SuiviAvisAdressesAdaptateur(SortEnvoisCommandes sorts) {
        this.sorts = sorts;
    }

    @Override
    public void echec(LocataireId locataire, AvisEnEchecVue avis) {
        if (AVIS_DE_BON.contains(avis.type())) {
            sorts.echec(locataire, new SortEnvoiVue(avis.reference(), SortEnvoiVue.COURRIEL, avis.rang(), avis.le()));
        }
    }
}
