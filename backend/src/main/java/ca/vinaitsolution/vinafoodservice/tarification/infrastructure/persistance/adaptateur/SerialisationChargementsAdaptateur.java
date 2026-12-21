package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouIndisponible;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Verrou applicatif de transaction ({@link VerrouTransactionnel}) sur le couple (tenant, fournisseur) : libéré à la fin de la
 * transaction, validée ou annulée, jamais retenu par une connexion du pool ; attente bornée. Les adaptateurs appelés par le
 * traitement rejoignent la transaction ouverte ici.
 * <p>
 * La transaction doit être en {@code READ COMMITTED} (la configuration le fixe) : chaque instruction prise après le verrou voit
 * alors ce que le détenteur précédent a validé. En {@code REPEATABLE READ}, l'instantané serait pris avant le verrou, et le second
 * chargement comparerait ses prix à ceux d'avant le premier.
 */
public class SerialisationChargementsAdaptateur implements SerialisationChargements {

    private final TransactionTemplate transaction;
    private final VerrouTransactionnel verrou;
    private final PorteeLocataire portee;
    private final Duration attente;

    public SerialisationChargementsAdaptateur(TransactionTemplate transaction, VerrouTransactionnel verrou, PorteeLocataire portee,
                                              Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente du verrou des chargements doit valoir au moins 1 ms");
        }
        this.transaction = transaction;
        this.verrou = verrou;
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
        try {
            // Clé sans usage en tête : texte des versions déjà en service (CleVerrou).
            verrou.prendre(new CleVerrou(locataire.valeur() + ":" + fournisseur.valeur()), attente);
        } catch (VerrouIndisponible tenu) {
            throw new ChargementEnCours();
        }
    }
}
