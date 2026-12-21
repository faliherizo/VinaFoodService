package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouIndisponible;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.InventaireOccupe;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Verrou applicatif de transaction ({@link VerrouTransactionnel}) sur le couple (tenant, site), comme celui des chargements de prix
 * (VF-03c) : libéré à la fin de la transaction, attente bornée. La transaction est en {@code READ COMMITTED} : la position lue après le verrou voit les mouvements validés par le
 * détenteur précédent, donc le coût moyen est calculé sur la position à jour (ADR 0124).
 */
public class SerialisationInventaireAdaptateur implements SerialisationInventaire {

    private final TransactionTemplate transaction;
    private final VerrouTransactionnel verrou;
    private final PorteeLocataire portee;
    private final Duration attente;

    public SerialisationInventaireAdaptateur(TransactionTemplate transaction, VerrouTransactionnel verrou, PorteeLocataire portee,
                                             Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente du verrou de l'inventaire doit valoir au moins 1 ms");
        }
        this.transaction = transaction;
        this.verrou = verrou;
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
        try {
            verrou.prendre(CleVerrou.deLObjet("inventaire", locataire, site.valeur()), attente);
        } catch (VerrouIndisponible tenu) {
            throw new InventaireOccupe();
        }
    }
}
