package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Moment d'un relevé des licences (ADR 0114) : l'instant où les décomptes sont lus et le <strong>jour du relevé</strong>, date civile
 * du tenant dans son fuseau horaire à cet instant. Un relevé par jour : le jour est la période de mesure.
 */
public record JourReleve(LocalDate jour, Instant releveLe) {

    public JourReleve {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(releveLe, "releveLe");
    }

    /** Le jour du tenant à l'instant donné : le même instant tombe la veille à Vancouver et le jour même à Montréal. */
    public static JourReleve a(Instant instant, FuseauHoraire fuseau) {
        return new JourReleve(instant.atZone(ZoneId.of(fuseau.valeur())).toLocalDate(), instant);
    }
}
