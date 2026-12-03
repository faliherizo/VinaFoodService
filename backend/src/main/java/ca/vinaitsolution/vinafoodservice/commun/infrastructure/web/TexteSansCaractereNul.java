package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.module.SimpleModule;

/**
 * Aucun caractère nul (U+0000) dans un texte reçu (tests de pénétration, 22 novembre 2026) : PostgreSQL le refuse dans une colonne
 * {@code text}, ce qui changeait une donnée invalide en erreur 500. Refusé dès la lecture du corps, pour tous les champs de toutes les
 * routes : la demande est illisible (400, {@code commun.requete.illisible}).
 */
public final class TexteSansCaractereNul extends StringDeserializer {

    private static final char NUL = '\u0000';

    /** Module Jackson enregistré par Spring Boot : remplace la lecture des textes de tous les corps JSON. */
    public static SimpleModule module() {
        SimpleModule module = new SimpleModule("vinafood-texte-sans-caractere-nul");
        module.addDeserializer(String.class, new TexteSansCaractereNul());
        return module;
    }

    @Override
    public String deserialize(JsonParser lecteur, DeserializationContext contexte) throws JacksonException {
        String texte = super.deserialize(lecteur, contexte);
        if (texte != null && texte.indexOf(NUL) >= 0) {
            throw MismatchedInputException.from(lecteur, String.class, "Caractère nul refusé dans un texte");
        }
        return texte;
    }
}
