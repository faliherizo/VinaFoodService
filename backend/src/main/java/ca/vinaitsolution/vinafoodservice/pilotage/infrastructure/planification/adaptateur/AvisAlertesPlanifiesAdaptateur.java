package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.planification.adaptateur;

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
 * Passage périodique des avis d'alertes (VF-50, ADR 0178) : chaque tenant actif, toutes pages du registre parcourues, est servi ;
 * un tenant en échec est journalisé (type d'exception seulement) et n'empêche pas de servir les suivants.
 */
public class AvisAlertesPlanifiesAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(AvisAlertesPlanifiesAdaptateur.class);
    private static final String PASSAGE = "pilotage.avis-alertes";

    private final RepertoireLocatairesActifs locataires;
    private final Consumer<LocataireId> emission;

    public AvisAlertesPlanifiesAdaptateur(RepertoireLocatairesActifs locataires, Consumer<LocataireId> emission) {
        this.locataires = locataires;
        this.emission = emission;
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
            emission.accept(new LocataireId(UUID.fromString(locataire)));
        } catch (RuntimeException echec) {
            JOURNAL.error("Avis des alertes en échec pour ce tenant : {}", echec.getClass().getSimpleName());
        }
    }
}
