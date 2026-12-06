package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ServirEchangesDusCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionBons;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;

import java.time.Duration;
import java.time.Instant;

/**
 * Passage planifié des échanges d'un tenant (ADR 0157) : tirages de prix échus, puis envois de bons dus, chacun réservé avant l'appel
 * (bail de {@link #BAIL}) et borné à {@value #LIMITE} par passage. Les appels se font hors transaction ; un échange en échec n'arrête pas
 * les suivants. Les listes tirées sont chargées au nom du compte de service des connecteurs.
 */
public class ServirEchangesDusGestionnaire {

    public static final Acteur COMPTE_DE_SERVICE = new Acteur("connecteur-fournisseur");
    static final Duration BAIL = Duration.ofMinutes(5);
    static final int LIMITE = 50;

    private final Sources sources;
    private final TirageListesPrix tirage;
    private final ExpeditionBons expedition;
    private final Horloge horloge;

    /** Connecteurs et envois à réserver. */
    public record Sources(ConnecteurRepository connecteurs, EnvoiBonRepository envois) {
    }

    public ServirEchangesDusGestionnaire(Sources sources, TirageListesPrix tirage, ExpeditionBons expedition, Horloge horloge) {
        this.sources = sources;
        this.tirage = tirage;
        this.expedition = expedition;
        this.horloge = horloge;
    }

    public void traiter(ServirEchangesDusCommande commande) {
        Instant maintenant = horloge.maintenant();
        sources.connecteurs().reserverTirages(commande.locataire(), maintenant, BAIL, LIMITE)
                .forEach(connecteur -> tirage.tirer(connecteur, COMPTE_DE_SERVICE));
        sources.envois().reserver(commande.locataire(), maintenant, BAIL, LIMITE).forEach(expedition::expedier);
    }
}
