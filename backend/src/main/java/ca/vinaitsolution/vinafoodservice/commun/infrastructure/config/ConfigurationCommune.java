package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.web.DatesPlausibles;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.web.TexteSansCaractereNul;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JacksonModule;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Horloge, langue négociée et lecture des textes reçus. Le fuseau est celui de la plateforme ; le fuseau propre à chaque tenant arrive avec MT-01. */
@Configuration
public class ConfigurationCommune {

    private static final List<Class<?>> COLLECTIONS = List.of(List.class, Set.class, Collection.class);
    static final Locale FRANCAIS = Locale.forLanguageTag("fr-CA");
    static final Locale ANGLAIS = Locale.forLanguageTag("en-CA");

    /** Textes reçus sans caractère nul, sur toutes les routes (TexteSansCaractereNul). */
    @Bean
    JacksonModule texteSansCaractereNul() {
        return TexteSansCaractereNul.module();
    }

    /** Dates plausibles dans les corps JSON (écarts E-08, E-17). */
    @Bean
    JacksonModule datesPlausibles() {
        return DatesPlausibles.module();
    }

    /**
     * Un élément nul dans une liste ou un ensemble du corps est ignoré (écart E-09) : il ne porte aucune valeur, et la validation
     * ordinaire juge la liste restante (une liste devenue vide reçoit son erreur de champ) au lieu d'une erreur 500. Les tables
     * ({@code Map}) ne sont pas visées : un champ vide d'un formulaire du tenant y est légitimement nul.
     */
    @Bean
    JsonMapperBuilderCustomizer elementsNulsIgnores() {
        JsonSetter.Value refus = JsonSetter.Value.forContentNulls(Nulls.SKIP);
        return constructeur -> COLLECTIONS.forEach(type -> constructeur.withConfigOverride(type, regle -> regle.setNullHandling(refus)));
    }

    /**
     * Un nombre décimal reçu pour un entier (capacité, quantité comptée…) est refusé (400) au lieu d'être tronqué en silence :
     * {@code 2.5} couverts ne devient jamais {@code 2}.
     */
    @Bean
    JsonMapperBuilderCustomizer decimauxRefusesPourUnEntier() {
        return constructeur -> constructeur.disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }

    @Bean
    Clock horloge(@Value("${vinafood.fuseau-horaire}") String fuseau) {
        return Clock.system(ZoneId.of(fuseau));
    }

    @Bean
    LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolveur = new AcceptHeaderLocaleResolver();
        resolveur.setSupportedLocales(List.of(FRANCAIS, ANGLAIS));
        resolveur.setDefaultLocale(FRANCAIS);
        return resolveur;
    }
}
