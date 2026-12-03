package ca.vinaitsolution.vinafoodservice.retention.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Purge périodique (MT-08 b, règle 2) : un passage par tenant actif, toutes pages du registre parcourues, chacun dans sa transaction
 * (destruction et consignation validées ensemble). Déclenchée par {@code ConfigurationPlanificationRetention}.
 */
public class PurgePlanifieeAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(PurgePlanifieeAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final PurgerGestionnaire purge;
    private final TransactionTemplate transaction;

    public PurgePlanifieeAdaptateur(RepertoireLocatairesActifs locataires, PurgerGestionnaire purge, TransactionTemplate transaction) {
        this.locataires = locataires;
        this.purge = purge;
        this.transaction = transaction;
    }

    public void purger() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("retention.purge")) {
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
            purger(locataire);
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Purge interrompue pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Purge en échec pour ce tenant", imprevue);
        }
    }

    private void purger(String locataire) {
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(UUID.fromString(locataire)))));
    }
}
