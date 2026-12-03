package ca.vinaitsolution.vinafoodservice.notification.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.ExpedierNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Expédition périodique (MT-08 a, règle 4) : un lot par tenant actif, toutes pages du registre parcourues, chacun dans sa transaction (lot verrouillé, mise à jour des
 * statuts). Déclenchée par {@code ConfigurationPlanificationNotification}.
 */
public class ExpeditionPlanifieeAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ExpeditionPlanifieeAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final ExpedierNotificationsGestionnaire expedition;
    private final TransactionTemplate transaction;

    public ExpeditionPlanifieeAdaptateur(RepertoireLocatairesActifs locataires, ExpedierNotificationsGestionnaire expedition,
                                         TransactionTemplate transaction) {
        this.locataires = locataires;
        this.expedition = expedition;
        this.transaction = transaction;
    }

    public void expedier() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("notification.expedition")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::servir);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::servir);
            }
        }
    }

    /** Le tenant servi reste dans le contexte du journal jusqu'à la fin, erreur comprise (les ressources ferment avant un catch). */
    private void servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            servirSansInterrompre(locataire);
        }
    }

    /** Un tenant en échec est journalisé et n'empêche pas de servir les suivants (MT-02 bis, règle 4). */
    private void servirSansInterrompre(String locataire) {
        try {
            expedier(locataire);
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Expédition interrompue pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Expédition en échec pour ce tenant", imprevue);
        }
    }

    private void expedier(String locataire) {
        transaction.executeWithoutResult(etat -> expedition.traiter(new ExpedierNotificationsCommande(new LocataireId(UUID.fromString(locataire)))));
    }
}
