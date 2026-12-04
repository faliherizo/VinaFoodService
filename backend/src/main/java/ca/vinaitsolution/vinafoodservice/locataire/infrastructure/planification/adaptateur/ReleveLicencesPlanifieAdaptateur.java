package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReleverLicencesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Relevé planifié des licences (ENF-16, ADR 0114) : un passage par tenant actif, toutes pages du registre parcourues, chacun dans sa
 * transaction. Déclenché par {@code ConfigurationPlanificationLicences} ; un passage de plus le même jour n'écrit rien.
 */
public class ReleveLicencesPlanifieAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ReleveLicencesPlanifieAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final ReleverLicencesGestionnaire releve;
    private final TransactionTemplate transaction;

    public ReleveLicencesPlanifieAdaptateur(RepertoireLocatairesActifs locataires, ReleverLicencesGestionnaire releve,
                                            TransactionTemplate transaction) {
        this.locataires = locataires;
        this.releve = releve;
        this.transaction = transaction;
    }

    public void relever() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("locataire.releve-licences")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::servir);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::servir);
            }
        }
    }

    /** Le tenant servi reste dans le contexte du journal jusqu'à la fin, erreur comprise. */
    private void servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            servirSansInterrompre(locataire);
        }
    }

    /** Un tenant en échec est journalisé (classe d'exception seulement) et n'empêche pas de servir les suivants. */
    private void servirSansInterrompre(String locataire) {
        try {
            transaction.executeWithoutResult(etat -> releve.traiter(new ReleverLicencesCommande(new LocataireId(UUID.fromString(locataire)))));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Relevé des licences interrompu pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Relevé des licences en échec pour ce tenant : {}", imprevue.getClass().getSimpleName());
        }
    }
}
