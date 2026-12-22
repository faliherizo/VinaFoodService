package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Flux du compteur des avis non lus (VF-77, ADR 0194), par instance : battement toutes les 25 s (sous les 60 s d'inactivité de nginx
 * et du répartiteur), 5 flux par personne, 1 000 en tout. Une valeur absente ou non positive prend sa valeur par défaut.
 */
@ConfigurationProperties("vinafood.pilotage.flux-avis")
public record ProprietesFluxAvis(Duration battement, int parPersonne, int parInstance) {

    public static final Duration BATTEMENT = Duration.ofSeconds(25);
    public static final int PAR_PERSONNE = 5;
    public static final int PAR_INSTANCE = 1_000;

    public ProprietesFluxAvis {
        battement = battement == null || battement.isNegative() || battement.isZero() ? BATTEMENT : battement;
        parPersonne = parPersonne < 1 ? PAR_PERSONNE : parPersonne;
        parInstance = parInstance < 1 ? PAR_INSTANCE : parInstance;
    }
}
