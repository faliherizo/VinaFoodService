package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.PurgerJournalClesCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;

import java.util.UUID;

/**
 * Passage périodique de la purge du journal des clés (VF-40, ADR 0168) : chaque tenant actif, toutes pages parcourues, est purgé dans
 * sa propre transaction (celle du dépôt). Un tenant en échec est journalisé, sans contenu, et n'empêche pas de purger les suivants.
 * Déclenché par {@code ConfigurationPlanificationSynchronisation}.
 */
public class PurgeJournalClesPlanifieeAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(PurgeJournalClesPlanifieeAdaptateur.class);
    private static final String PASSAGE = "synchronisation.purge";

    private final RepertoireLocatairesActifs locataires;
    private final PurgerJournalClesGestionnaire purge;

    public PurgeJournalClesPlanifieeAdaptateur(RepertoireLocatairesActifs locataires, PurgerJournalClesGestionnaire purge) {
        this.locataires = locataires;
        this.purge = purge;
    }

    public void purger() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage(PASSAGE)) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::purger);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::purger);
            }
        }
    }

    /** Le tenant purgé reste dans le contexte du journal jusqu'à la fin, erreur comprise. */
    private void purger(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            purgerSansInterrompre(locataire);
        }
    }

    private void purgerSansInterrompre(String locataire) {
        try {
            purge.traiter(new PurgerJournalClesCommande(new LocataireId(UUID.fromString(locataire))));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Purge du journal des clés interrompue pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Purge du journal des clés en échec pour ce tenant : {}", imprevue.getClass().getSimpleName());
        }
    }
}
