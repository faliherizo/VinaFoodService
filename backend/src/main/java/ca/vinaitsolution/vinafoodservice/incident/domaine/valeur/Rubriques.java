package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import java.time.Instant;
import java.util.Objects;

/**
 * Les six rubriques du signalement (CT-10.15.04 b) : i) renseignements visés, ii) circonstances et cause, iii) période de l'événement,
 * iv) moment de la prise de connaissance, v) personnes concernées (dont au Québec), vi) mesures prises ou envisagées.
 */
public record Rubriques(String renseignementsVises, String circonstances, Periode periode, Instant priseConnaissance,
                        Personnes personnes, String mesures) {

    /** Période (ou approximation) de l'événement. */
    public record Periode(Instant debut, Instant fin) {

        public Periode {
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(fin, "fin");
            if (fin.isBefore(debut)) {
                throw new IllegalArgumentException("période inversée");
            }
        }
    }

    /** Nombre de personnes concernées et, parmi elles, résidant au Québec (ou approximations). */
    public record Personnes(long concernees, long auQuebec) {

        public Personnes {
            if (concernees < 0 || auQuebec < 0 || auQuebec > concernees) {
                throw new IllegalArgumentException("nombres de personnes incohérents");
            }
        }
    }

    public Rubriques {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(priseConnaissance, "priseConnaissance");
        Objects.requireNonNull(personnes, "personnes");
        if (!TexteRubrique.estValide(renseignementsVises) || !TexteRubrique.estValide(circonstances) || !TexteRubrique.estValide(mesures)) {
            throw new IllegalArgumentException("rubrique vide ou trop longue");
        }
    }
}
