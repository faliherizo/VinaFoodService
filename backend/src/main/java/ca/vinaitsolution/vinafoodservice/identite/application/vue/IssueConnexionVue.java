package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Issue d'un mot de passe juste : la session, ou le défi du second facteur à relever (hors réseau). */
public record IssueConnexionVue(Optional<SessionLocaleVue> session, Optional<Defi> defi) {

    /** Défi à rendre au client ; ne vaut qu'une vérification du code. Jamais dans {@code toString()}. */
    public record Defi(String valeur, Instant expireLe) {

        public Defi {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(expireLe, "expireLe");
        }

        @Override
        public String toString() {
            return "Defi[***, expireLe=" + expireLe + "]";
        }
    }

    public IssueConnexionVue {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(defi, "defi");
        if (session.isPresent() == defi.isPresent()) {
            throw new IllegalArgumentException("Une session ou un défi, exactement");
        }
    }

    public static IssueConnexionVue ouverte(SessionLocaleVue session) {
        return new IssueConnexionVue(Optional.of(session), Optional.empty());
    }

    public static IssueConnexionVue secondFacteur(Defi defi) {
        return new IssueConnexionVue(Optional.empty(), Optional.of(defi));
    }
}
