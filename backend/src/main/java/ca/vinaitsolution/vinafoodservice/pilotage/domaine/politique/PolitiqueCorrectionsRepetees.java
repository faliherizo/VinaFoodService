package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Corrections répétées (EF-63, ADR 0155) : invariant du domaine. Une même donnée saisie n + 1 fois dans une fenêtre glissante de
 * T heures a été corrigée n fois ; elle est suspecte dès que n atteint le seuil, critique à deux fois le seuil. La rafale retenue
 * est la plus fournie (la première en cas d'égalité).
 */
public final class PolitiqueCorrectionsRepetees {

    private PolitiqueCorrectionsRepetees() {
    }

    /** Rafale de saisies d'une même donnée : première et dernière saisie, nombre de saisies. */
    public record Rafale(Instant premiere, Instant derniere, int saisies) {

        public Rafale {
            Objects.requireNonNull(premiere, "premiere");
            Objects.requireNonNull(derniere, "derniere");
        }

        /** Corrections : toutes les saisies sauf la première. */
        public int corrections() {
            return saisies - 1;
        }
    }

    /** Rafale suspecte parmi ces instants de saisie (dans l'ordre chronologique) ; vide sous le seuil. */
    public static Optional<Rafale> rafale(List<Instant> instants, Duration fenetre, int seuil) {
        Rafale meilleure = null;
        int debut = 0;
        for (int fin = 0; fin < instants.size(); fin++) {
            while (Duration.between(instants.get(debut), instants.get(fin)).compareTo(fenetre) > 0) {
                debut++;
            }
            int saisies = fin - debut + 1;
            if (meilleure == null || saisies > meilleure.saisies()) {
                meilleure = new Rafale(instants.get(debut), instants.get(fin), saisies);
            }
        }
        return Optional.ofNullable(meilleure).filter(rafale -> rafale.corrections() >= seuil);
    }

    public static GraviteAlerte gravite(Rafale rafale, int seuil) {
        return rafale.corrections() >= 2 * seuil ? GraviteAlerte.CRITIQUE : GraviteAlerte.AVERTISSEMENT;
    }
}
