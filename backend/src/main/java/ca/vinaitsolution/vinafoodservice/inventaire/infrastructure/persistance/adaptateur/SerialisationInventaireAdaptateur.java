package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.InventaireOccupe;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Verrou consultatif de transaction de PostgreSQL ({@code pg_advisory_xact_lock}) sur le hachage du couple (tenant, site), comme
 * celui des chargements de prix (VF-03c) : libéré à la fin de la transaction, attente bornée par {@code lock_timeout} le temps de la
 * prise du verrou. La transaction est en {@code READ COMMITTED} : la position lue après le verrou voit les mouvements validés par le
 * détenteur précédent, donc le coût moyen est calculé sur la position à jour (ADR 0124).
 */
public class SerialisationInventaireAdaptateur implements SerialisationInventaire {

    private static final String ATTENTE_DEPASSEE = "55P03";

    private final TransactionTemplate transaction;
    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final Duration attente;

    public SerialisationInventaireAdaptateur(TransactionTemplate transaction, JdbcClient jdbc, PorteeLocataire portee, Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente du verrou de l'inventaire doit valoir au moins 1 ms");
        }
        this.transaction = transaction;
        this.jdbc = jdbc;
        this.portee = portee;
        this.attente = attente;
    }

    @Override
    public <T> T sousVerrou(LocataireId locataire, SiteId site, Supplier<T> traitement) {
        return transaction.execute(statut -> {
            portee.appliquer(locataire);
            verrouiller(locataire, site);
            return traitement.get();
        });
    }

    private void verrouiller(LocataireId locataire, SiteId site) {
        String courant = jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single();
        regler(attente.toMillis() + "ms");
        try {
            jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))")
                    .param("cle", "inventaire:" + locataire.valeur() + ":" + site.valeur()).query().singleRow();
        } catch (DataAccessException refus) {
            throw estAttenteDepassee(refus) ? new InventaireOccupe() : refus;
        }
        regler(courant);
    }

    /** SQLSTATE 55P03 ({@code lock_not_available}) : PostgreSQL l'émet quand {@code lock_timeout} est atteint. */
    private static boolean estAttenteDepassee(DataAccessException refus) {
        return refus.getMostSpecificCause() instanceof SQLException cause && ATTENTE_DEPASSEE.equals(cause.getSQLState());
    }

    private void regler(String delai) {
        jdbc.sql("SELECT set_config('lock_timeout', :delai, true)").param("delai", delai).query().singleRow();
    }
}
