package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Défense en profondeur (RLS, ADR 0004) : chaque transaction déclare son tenant dans {@code app.locataire_id}, que la politique
 * de chaque table compare à {@code locataire_id}. Portée transaction ({@code set_config(..., true)}) : rien ne fuit vers la
 * requête suivante qui réutilise la connexion. Oublier l'appel échoue fermé (aucune ligne visible).
 */
@Component
public class PorteeLocataire {

    private final JdbcClient jdbc;

    public PorteeLocataire(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void appliquer(LocataireId locataire) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("La portée du tenant exige une transaction");
        }
        jdbc.sql("SELECT set_config('app.locataire_id', :locataire, true)")
                .param("locataire", locataire.valeur().toString())
                .query().singleRow();
    }
}
