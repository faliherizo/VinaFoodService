package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.ext.javatime.deser.InstantDeserializer;
import tools.jackson.databind.ext.javatime.deser.LocalDateDeserializer;
import tools.jackson.databind.ext.javatime.deser.LocalDateTimeDeserializer;
import tools.jackson.databind.module.SimpleModule;
import org.springframework.core.convert.converter.Converter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.Temporal;

/**
 * Dates plausibles à la frontière (écarts E-08 et E-17) : une année hors de [{@value #ANNEE_MINIMALE}, {@value #ANNEE_MAXIMALE}] est
 * refusée à la lecture du corps JSON (400, {@code commun.requete.illisible}) et d'un paramètre de requête (400, paramètre invalide).
 * Sans cette borne, une date bien formée comme {@code +999999999-12-31} finissait en erreur 500 ou en {@code -infinity} dans la base.
 */
public final class DatesPlausibles {

    public static final int ANNEE_MINIMALE = 1800;
    public static final int ANNEE_MAXIMALE = 2200;

    private DatesPlausibles() {
    }

    /** Module Jackson enregistré par Spring Boot : remplace la lecture des dates de tous les corps JSON. */
    public static SimpleModule module() {
        SimpleModule module = new SimpleModule("vinafood-dates-plausibles");
        module.addDeserializer(LocalDate.class, new Bornee<>(LocalDateDeserializer.INSTANCE, LocalDate.class));
        module.addDeserializer(LocalDateTime.class, new Bornee<>(LocalDateTimeDeserializer.INSTANCE, LocalDateTime.class));
        module.addDeserializer(Instant.class, new Bornee<>(InstantDeserializer.INSTANT, Instant.class));
        return module;
    }

    public static boolean estPlausible(Temporal date) {
        int annee = switch (date) {
            case LocalDate jour -> jour.getYear();
            case LocalDateTime moment -> moment.getYear();
            case Instant instant -> instant.atOffset(ZoneOffset.UTC).getYear();
            default -> throw new IllegalArgumentException("Type de date non pris en charge");
        };
        return annee >= ANNEE_MINIMALE && annee <= ANNEE_MAXIMALE;
    }

    /** Paramètre de requête {@code LocalDate} (ISO) borné : une date invraisemblable est un paramètre invalide. */
    public static Converter<String, LocalDate> convertisseurJour() {
        return texte -> {
            LocalDate jour = LocalDate.parse(texte.strip());
            if (!estPlausible(jour)) {
                throw new IllegalArgumentException("Date invraisemblable");
            }
            return jour;
        };
    }

    /** Lecture déléguée au désérialiseur standard, puis bornée. */
    private static final class Bornee<T extends Temporal> extends ValueDeserializer<T> {

        private final ValueDeserializer<? extends T> standard;
        private final Class<T> type;

        private Bornee(ValueDeserializer<? extends T> standard, Class<T> type) {
            this.standard = standard;
            this.type = type;
        }

        @Override
        public T deserialize(JsonParser lecteur, DeserializationContext contexte) throws JacksonException {
            T date = standard.deserialize(lecteur, contexte);
            if (date != null && !estPlausible(date)) {
                throw MismatchedInputException.from(lecteur, type, "Date invraisemblable");
            }
            return date;
        }
    }
}
