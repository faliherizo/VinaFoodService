package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.LocalDate;
import java.util.List;

/**
 * Conversions de la couche Web : paramètres de date bornés (écart E-08), et corps JSON seulement (écart E-18) — le convertisseur YAML
 * qu'apporte une dépendance de documentation n'ouvre aucune route : une surface d'analyse de moins.
 */
@Configuration
public class ConvertisseursWeb implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registre) {
        registre.addConverter(String.class, LocalDate.class, DatesPlausibles.convertisseurJour());
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> convertisseurs) {
        convertisseurs.removeIf(ConvertisseursWeb::estYaml);
    }

    static boolean estYaml(HttpMessageConverter<?> convertisseur) {
        return convertisseur.getSupportedMediaTypes().stream().anyMatch(type -> type.getSubtype().contains("yaml")
                && !MediaType.ALL.equals(type));
    }
}
