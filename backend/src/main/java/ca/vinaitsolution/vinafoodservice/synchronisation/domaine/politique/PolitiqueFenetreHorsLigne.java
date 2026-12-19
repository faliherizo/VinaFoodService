package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.politique;

import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.OperationExpiree;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.OperationFuture;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Fenêtre d'admission d'une saisie rejouée (ADR 0102) : ni plus ancienne que la durée de vie hors ligne du tenant, ni postérieure à
 * l'instant du serveur au-delà d'une tolérance d'horloge de cinq minutes (dérive admise d'une tablette).
 */
public record PolitiqueFenetreHorsLigne(DureeHorsLigne duree) {

    static final Duration TOLERANCE_HORLOGE = Duration.ofMinutes(5);

    public PolitiqueFenetreHorsLigne {
        Objects.requireNonNull(duree, "duree");
    }

    /**
     * @throws OperationExpiree si la saisie est plus ancienne que la durée de vie hors ligne
     * @throws OperationFuture  si la saisie est datée au-delà de la tolérance d'horloge
     */
    public void verifier(Instant saisieLe, Instant maintenant) {
        if (saisieLe.isAfter(maintenant.plus(TOLERANCE_HORLOGE))) {
            throw new OperationFuture();
        }
        if (duree.echeance(saisieLe).isBefore(maintenant)) {
            throw new OperationExpiree();
        }
    }

    /**
     * Instant avant lequel une clé reçue ne peut plus servir (ADR 0168) : toute saisie reçue avant lui était datée, tolérance
     * d'horloge comprise, d'avant la fenêtre ; son rejeu serait refusé comme expiré, sa clé peut donc être effacée sans risque de
     * doublon.
     */
    public Instant seuilDePurge(Instant maintenant) {
        return duree.origine(maintenant).minus(TOLERANCE_HORLOGE);
    }
}
