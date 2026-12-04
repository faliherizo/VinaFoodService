package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Session lue dans le jeton vérifié : instant d'authentification ({@code auth_time}, secondes ou instant déjà converti), méthode
 * ({@code methode}) et méthodes vérifiées ({@code amr}, ADR 0045).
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
        Set<String> preuves = new HashSet<>();
        Stream.of(RevendicationsJeton.METHODES_VERIFIEES, RevendicationsJeton.CONTEXTES_AUTHENTIFICATION)
                .map(AuthentificationCourante.jeton()::getClaimAsStringList).filter(Objects::nonNull).forEach(preuves::addAll);
        return Set.copyOf(preuves);
    }
}
