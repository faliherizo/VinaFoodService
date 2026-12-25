package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SortEnvoisCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Predicate;

/**
 * Port publié (VF-92, ADR 0206) et sort des envois par API : le sort de l'envoi d'un bon, signalé par le module qui l'envoie, est
 * consigné sur la commande après la validation de la transaction de l'appelant (s'il en a une), dans une transaction propre. Une
 * écriture concurrente de la commande ne défait donc pas le lot d'expédition qui a signalé l'échec ; le conflit de version est retenté
 * sur la commande relue, au plus {@value #ESSAIS} fois, puis le sort est laissé (l'envoi reste visible dans sa boîte d'envoi).
 */
public class SortEnvoisCommandesAdaptateur implements SortEnvoisCommandes {

    static final int ESSAIS = 3;

    private final Predicate<ConsignerSortEnvoiCommande> consignation;
    private final TransactionTemplate transaction;

    public SortEnvoisCommandesAdaptateur(Predicate<ConsignerSortEnvoiCommande> consignation, PlatformTransactionManager gestionnaire) {
        this.consignation = consignation;
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void echec(LocataireId locataire, SortEnvoiVue sort) {
        consigner(new ConsignerSortEnvoiCommande(locataire, new CommandeId(sort.commande()), CanalEnvoi.valueOf(sort.canal()),
                sort.avenant(), false));
    }

    /** Consigne le sort après la validation de la transaction courante, ou aussitôt hors transaction. */
    public void consigner(ConsignerSortEnvoiCommande commande) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            essayer(commande);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                essayer(commande);
            }
        });
    }

    private void essayer(ConsignerSortEnvoiCommande commande) {
        for (int essai = 1; essai <= ESSAIS; essai++) {
            try {
                transaction.executeWithoutResult(statut -> consignation.test(commande));
                return;
            } catch (ModificationConcurrente conflit) {
                // Commande écrite entre-temps : relue au prochain essai.
            }
        }
    }
}
