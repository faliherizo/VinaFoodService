package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Période d'une session locale (B.8.3, ASVS V3.3.2) : elle expire au plus tôt de « maintenant + délai d'inactivité » et de
 * « authentification + durée absolue », la durée absolue étant la plus stricte de celle de la plateforme et de celle du tenant.
 * L'instant d'authentification est reconduit tel quel à chaque renouvellement.
 */
public record PeriodeSession(Duration inactivite, Instant authentifieLe, Optional<DureeAbsolueSession> absolueDuTenant) {

    public PeriodeSession {
        Objects.requireNonNull(inactivite, "inactivite");
        Objects.requireNonNull(authentifieLe, "authentifieLe");
        Objects.requireNonNull(absolueDuTenant, "absolueDuTenant");
    }

    /** Durée absolue applicable : celle de la plateforme, resserrée par celle du tenant si elle est plus courte. */
    public Duration absolue(Duration absolueDeLaPlateforme) {
        return absolueDuTenant.map(DureeAbsolueSession::duree).filter(tenant -> tenant.compareTo(absolueDeLaPlateforme) < 0)
                .orElse(absolueDeLaPlateforme);
    }

    public Instant echeance(Instant maintenant, Duration absolueDeLaPlateforme) {
        Instant parInactivite = maintenant.plus(inactivite);
        Instant parDureeAbsolue = authentifieLe.plus(absolue(absolueDeLaPlateforme));
        return parInactivite.isBefore(parDureeAbsolue) ? parInactivite : parDureeAbsolue;
    }

    /** La durée absolue fixée par le tenant est-elle atteinte ? (Celle de la plateforme est contrôlée au décodage du jeton.) */
    public boolean depasseLaDureeDuTenant(Instant maintenant) {
        return absolueDuTenant.filter(tenant -> !maintenant.isBefore(authentifieLe.plus(tenant.duree()))).isPresent();
    }
}
