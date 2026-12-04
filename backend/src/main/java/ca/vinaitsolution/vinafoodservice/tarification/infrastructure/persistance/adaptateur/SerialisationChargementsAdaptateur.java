package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Verrou consultatif de transaction de PostgreSQL ({@code pg_advisory_xact_lock}) sur le hachage du couple (tenant, fournisseur) :
 * libéré à la fin de la transaction, validée ou annulée, jamais retenu par une connexion du pool. L'attente est bornée par
 * {@code lock_timeout} le temps de la seule prise du verrou, puis la valeur courante est rétablie. Une collision de hachage ne fait
 * que sérialiser deux couples, sans risque. Les adaptateurs appelés par le traitement rejoignent la transaction ouverte ici.
 * <p>
 * La transaction doit être en {@code READ COMMITTED} (la configuration le fixe) : chaque instruction prise après le verrou voit
 * alors ce que le détenteur précédent a validé. En {@code REPEATABLE READ}, l'instantané serait pris avant le verrou, et le second
 * chargement comparerait ses prix à ceux d'avant le premier. L'attente se compte au moins en millisecondes, car PostgreSQL lit
 * {@code lock_timeout = 0} comme une attente illimitée.
 */
public class SerialisationChargementsAdaptateur implements SerialisationChargements {

    private static final String ATTENTE_DEPASSEE = "55P03";

    private final TransactionTemplate transaction;
    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final Duration attente;

    public SerialisationChargementsAdaptateur(TransactionTemplate transaction, JdbcClient jdbc, PorteeLocataire portee, Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente du verrou des chargements doit valoir au moins 1 ms");
        }
        this.transaction = transaction;
        this.jdbc = jdbc;
        this.portee = portee;
        this.attente = attente;
    }

    @Override
    public <T> T sousVerrou(LocataireId locataire, FournisseurId fournisseur, Supplier<T> traitement) {
        return transaction.execute(statut -> {
            portee.appliquer(locataire);
            verrouiller(locataire, fournisseur);
            return traitement.get();
        });
    }

    private void verrouiller(LocataireId locataire, FournisseurId fournisseur) {
        String courant = jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single();
        regler(attente.toMillis() + "ms");
        try {
            jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))")
                    .param("cle", locataire.valeur() + ":" + fournisseur.valeur())
                    .query().singleRow();
        } catch (DataAccessException refus) {
            throw estAttenteDepassee(refus) ? new ChargementEnCours() : refus;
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
