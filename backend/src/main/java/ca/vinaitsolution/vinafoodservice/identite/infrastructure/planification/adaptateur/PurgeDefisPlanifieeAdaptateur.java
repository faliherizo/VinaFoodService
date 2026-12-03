package ca.vinaitsolution.vinafoodservice.identite.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;

import java.util.UUID;

/**
 * Purge périodique des défis du second facteur expirés ou épuisés (ADR 0045) : un lot borné par tenant actif, sous sa RLS. Un défi ne
 * vaut que 5 minutes ; celui qu'on n'a jamais relevé ne reste pas en base. Un tenant en échec n'empêche pas de servir les suivants.
 */
public class PurgeDefisPlanifieeAdaptateur {

    static final int LOT = 1000;
    private static final Logger JOURNAL = LoggerFactory.getLogger(PurgeDefisPlanifieeAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final DefiSecondFacteurRepository defis;
    private final Horloge horloge;

    public PurgeDefisPlanifieeAdaptateur(RepertoireLocatairesActifs locataires, DefiSecondFacteurRepository defis, Horloge horloge) {
        this.locataires = locataires;
        this.defis = defis;
        this.horloge = horloge;
    }

    /** @return le nombre de défis retirés, tous tenants servis */
    public int purger() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("identite.purge-defis")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            int retires = page.elements().stream().mapToInt(this::servir).sum();
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                retires += locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().stream()
                        .mapToInt(this::servir).sum();
            }
            return retires;
        }
    }

    private int servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            return defis.supprimerEchus(new LocataireId(UUID.fromString(locataire)), horloge.maintenant(), LOT);
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Purge des défis interrompue pour ce tenant : {}", indisponible.getClass().getSimpleName());
            return 0;
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Purge des défis en échec pour ce tenant", imprevue);
            return 0;
        }
    }
}
