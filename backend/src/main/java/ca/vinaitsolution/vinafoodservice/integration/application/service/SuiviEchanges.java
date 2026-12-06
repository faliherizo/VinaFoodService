package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Suivi des échanges sortants (VF-28) : le disjoncteur ouvert empêche l'appel ; chaque appel est chronométré, consigné au journal (résumé
 * seulement) et tient la santé du connecteur. L'appel se fait hors de toute transaction : chaque écriture a la sienne.
 */
public class SuiviEchanges {

    private final ConnecteurRepository connecteurs;
    private final EchangeRepository journal;
    private final Horloge horloge;
    private final PolitiqueResilience politique;

    /** Résumé d'un échange réussi, tiré de son résultat. */
    @FunctionalInterface
    public interface Resumeur<T> {
        Echange.Resume resumer(T resultat);
    }

    /** Appel et sa manière de le résumer. */
    public record Appel<T>(TypeEchange type, Supplier<T> execution, Resumeur<T> resumeur) {

        public Appel {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(execution, "execution");
            Objects.requireNonNull(resumeur, "resumeur");
        }
    }

    public SuiviEchanges(ConnecteurRepository connecteurs, EchangeRepository journal, Horloge horloge, PolitiqueResilience politique) {
        this.connecteurs = connecteurs;
        this.journal = journal;
        this.horloge = horloge;
        this.politique = politique;
    }

    public PolitiqueResilience politique() {
        return politique;
    }

    /**
     * Exécute l'appel si le disjoncteur est fermé, le consigne et tient la santé.
     *
     * @throws EchangeEchoue si le disjoncteur est ouvert (rien n'est appelé) ou si l'appel échoue (après consignation)
     */
    public <T> T executer(Connecteur connecteur, Appel<T> appel) {
        Instant debut = horloge.maintenant();
        SanteConnecteur sante = connecteurs.sante(connecteur.locataire(), connecteur.fournisseur());
        if (sante.estOuvert(debut)) {
            throw new EchangeEchoue(EchangeEchoue.DISJONCTEUR);
        }
        try {
            T resultat = appel.execution().get();
            consigner(connecteur, new Echange.Nature(appel.type(), ResultatEchange.SUCCES, debut, duree(debut)),
                    appel.resumeur().resumer(resultat));
            connecteurs.noterSante(connecteur.locataire(), connecteur.fournisseur(), sante.apresSucces(debut));
            return resultat;
        } catch (EchangeEchoue echec) {
            consigner(connecteur, new Echange.Nature(appel.type(), ResultatEchange.ECHEC, debut, duree(debut)),
                    new Echange.Resume(0, 0, Optional.of(echec.code()), Optional.empty()));
            connecteurs.noterSante(connecteur.locataire(), connecteur.fournisseur(),
                    sante.apresEchec(new SanteConnecteur.Echec(debut, echec.code()), politique));
            throw echec;
        }
    }

    /** Consigne un échange entrant (avis de livraison), sans toucher à la santé des échanges sortants. */
    public void consignerEntrant(Connecteur connecteur, ResultatEchange resultat, Echange.Resume resume) {
        Instant maintenant = horloge.maintenant();
        consigner(connecteur, new Echange.Nature(TypeEchange.AVIS, resultat, maintenant, Duration.ZERO), resume);
    }

    private void consigner(Connecteur connecteur, Echange.Nature nature, Echange.Resume resume) {
        journal.consigner(connecteur.locataire(), new Echange(connecteur.locataire(), connecteur.fournisseur(), nature, resume));
    }

    private Duration duree(Instant debut) {
        Duration duree = Duration.between(debut, horloge.maintenant());
        return duree.isNegative() ? Duration.ZERO : duree;
    }
}
