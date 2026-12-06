package ca.vinaitsolution.vinafoodservice.integration.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Passage périodique des échanges (ADR 0157) : chaque tenant actif, toutes pages du registre parcourues, est servi hors transaction (les
 * appels réseau n'en tiennent aucune ; chaque écriture a la sienne). Un tenant en échec est journalisé, sans contenu ni secret, et
 * n'empêche pas de servir les suivants. Déclenché par {@code ConfigurationPlanificationEchanges}.
 */
public class EchangesPlanifiesAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(EchangesPlanifiesAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final String passage;
    private final Consumer<LocataireId> service;

    public EchangesPlanifiesAdaptateur(RepertoireLocatairesActifs locataires, ServirEchangesDusGestionnaire service) {
        this(locataires, "integration.echanges", locataire -> service.traiter(new ServirEchangesDusCommande(locataire)));
    }

    /** Passage nommé (contexte du journal) servant chaque tenant actif par {@code service} : échanges fournisseurs ou comptables (VF-27). */
    public EchangesPlanifiesAdaptateur(RepertoireLocatairesActifs locataires, String passage, Consumer<LocataireId> service) {
        this.locataires = locataires;
        this.passage = passage;
        this.service = service;
    }

    public void servir() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage(passage)) {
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

    private void servirSansInterrompre(String locataire) {
        try {
            service.accept(new LocataireId(UUID.fromString(locataire)));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Échanges interrompus pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Échanges en échec pour ce tenant : {}", imprevue.getClass().getSimpleName());
        }
    }
}
