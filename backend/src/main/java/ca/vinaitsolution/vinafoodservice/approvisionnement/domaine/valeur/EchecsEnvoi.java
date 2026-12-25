package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Échecs définitifs de l'envoi du bon, datés par canal (VF-92 ; ADR 0206) ; aucun tant que l'envoi n'a pas échoué. */
public record EchecsEnvoi(Optional<Instant> courriel, Optional<Instant> api) {

    public static final EchecsEnvoi AUCUN = new EchecsEnvoi(Optional.empty(), Optional.empty());

    public EchecsEnvoi {
        Objects.requireNonNull(courriel, "courriel");
        Objects.requireNonNull(api, "api");
    }

    public Optional<Instant> de(CanalEnvoi canal) {
        return canal == CanalEnvoi.COURRIEL ? courriel : api;
    }

    public boolean estVide() {
        return courriel.isEmpty() && api.isEmpty();
    }

    /** Échec du canal consigné à cet instant. */
    public EchecsEnvoi avec(CanalEnvoi canal, Instant le) {
        return canal == CanalEnvoi.COURRIEL ? new EchecsEnvoi(Optional.of(le), api) : new EchecsEnvoi(courriel, Optional.of(le));
    }

    /** Échec du canal levé. */
    public EchecsEnvoi sans(CanalEnvoi canal) {
        return canal == CanalEnvoi.COURRIEL ? new EchecsEnvoi(Optional.empty(), api) : new EchecsEnvoi(courriel, Optional.empty());
    }

    /** Canaux en échec. */
    public Set<CanalEnvoi> canaux() {
        Set<CanalEnvoi> canaux = EnumSet.noneOf(CanalEnvoi.class);
        courriel.ifPresent(le -> canaux.add(CanalEnvoi.COURRIEL));
        api.ifPresent(le -> canaux.add(CanalEnvoi.API));
        return Set.copyOf(canaux);
    }
}
