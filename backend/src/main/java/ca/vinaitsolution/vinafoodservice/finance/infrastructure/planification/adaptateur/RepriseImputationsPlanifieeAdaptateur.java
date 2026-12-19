package ca.vinaitsolution.vinafoodservice.finance.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Passage périodique de la file de reprise des imputations (VF-41, ADR 0169) : chaque tenant actif, toutes pages du registre
 * parcourues, est servi ; un tenant en échec est journalisé (type d'exception seulement) et n'empêche pas de servir les suivants.
 */
public class RepriseImputationsPlanifieeAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(RepriseImputationsPlanifieeAdaptateur.class);
    private static final String PASSAGE = "finance.reprise-imputations";

    private final RepertoireLocatairesActifs locataires;
    private final Consumer<LocataireId> reprise;

    public RepriseImputationsPlanifieeAdaptateur(RepertoireLocatairesActifs locataires, Consumer<LocataireId> reprise) {
        this.locataires = locataires;
        this.reprise = reprise;
    }

    public void servir() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage(PASSAGE)) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::servir);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::servir);
            }
        }
    }

    private void servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            reprise.accept(new LocataireId(UUID.fromString(locataire)));
        } catch (RuntimeException echec) {
            JOURNAL.error("Reprise des imputations en échec pour ce tenant : {}", echec.getClass().getSimpleName());
        }
    }
}
