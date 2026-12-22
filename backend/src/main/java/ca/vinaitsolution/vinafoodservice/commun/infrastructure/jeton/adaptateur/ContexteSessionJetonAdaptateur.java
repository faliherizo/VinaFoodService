package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Session lue dans le jeton vérifié : instant d'authentification ({@code auth_time}, secondes ou instant déjà converti), méthode
 * ({@code methode}), méthodes vérifiées ({@code amr}, ADR 0045) et expiration ({@code exp}, ADR 0194).
 */
@Component
public class ContexteSessionJetonAdaptateur implements ContexteSession {

    static final String METHODE_PAR_DEFAUT = "locale";

    @Override
    public Optional<Instant> authentifieLe() {
        Object valeur = AuthentificationCourante.jeton().getClaims().get(RevendicationsJeton.AUTHENTIFIE_LE);
        if (valeur instanceof Instant instant) {
            return Optional.of(instant);
        }
        return valeur instanceof Number secondes ? Optional.of(Instant.ofEpochSecond(secondes.longValue())) : Optional.empty();
    }

    @Override
    public String methode() {
        return Optional.ofNullable(AuthentificationCourante.jeton().getClaimAsString(RevendicationsJeton.METHODE))
                .orElse(METHODE_PAR_DEFAUT);
    }

    @Override
    public boolean avecSecondFacteur() {
        List<String> verifiees = AuthentificationCourante.jeton().getClaimAsStringList(RevendicationsJeton.METHODES_VERIFIEES);
        return verifiees != null && verifiees.contains(RevendicationsJeton.AMR_SECOND_FACTEUR);
    }

    @Override
    public Set<String> preuves() {
        return RevendicationsJeton.preuves(AuthentificationCourante.jeton());
    }

    @Override
    public Optional<Instant> expireLe() {
        return Optional.ofNullable(AuthentificationCourante.jeton().getExpiresAt());
    }
}
