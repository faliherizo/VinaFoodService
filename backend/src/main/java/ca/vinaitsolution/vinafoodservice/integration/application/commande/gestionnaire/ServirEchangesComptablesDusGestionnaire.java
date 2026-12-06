package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesComptablesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ImportComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Passage planifié des échanges comptables d'un tenant (VF-27 ; ADR 0161) : chargements échus (budgets, factures, paiements), chacun
 * reprogrammé à sa cadence après la fin du chargement, puis envois dus de la boîte d'envoi ; tous réservés avant l'appel (bail de
 * {@link #BAIL}), envois bornés à {@value #LIMITE} par passage. Les appels se font hors transaction.
 */
public class ServirEchangesComptablesDusGestionnaire {

    static final Duration BAIL = Duration.ofMinutes(5);
    static final int LIMITE = 50;

    private final Sources sources;
    private final ImportComptable importation;
    private final ExpeditionComptable expedition;
    private final Horloge horloge;

    /** Connecteur financier et boîte d'envoi. */
    public record Sources(ConnecteurComptableRepository connecteurs, EnvoiComptableRepository envois) {
    }

    public ServirEchangesComptablesDusGestionnaire(Sources sources, ImportComptable importation, ExpeditionComptable expedition,
                                                   Horloge horloge) {
        this.sources = sources;
        this.importation = importation;
        this.expedition = expedition;
        this.horloge = horloge;
    }

    public void traiter(ServirEchangesComptablesDusCommande commande) {
        Instant maintenant = horloge.maintenant();
        List<TypeChargement> dus = sources.connecteurs().reserverChargements(commande.locataire(), maintenant, BAIL);
        sources.connecteurs().charger(commande.locataire()).ifPresent(connecteur -> dus.forEach(type -> charger(connecteur, type)));
        sources.envois().reserver(commande.locataire(), maintenant, BAIL, LIMITE).forEach(expedition::expedier);
    }

    private void charger(ConnecteurComptable connecteur, TypeChargement type) {
        ChargementComptable chargement = importation.charger(connecteur, type, Declenchement.PLANIFIE);
        sources.connecteurs().programmerChargement(connecteur.locataire(), type,
                connecteur.parametres().cadences().de(type).intervalle().map(chargement.deroulement().fin()::plus));
    }
}
