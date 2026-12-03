package ca.vinaitsolution.vinafoodservice.bdd.socle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Messages de référence d'un système source ({@code src/test/resources/hl7/...}), partagés avec les essais d'intégration. */
public final class MessagesDeReference {

    private MessagesDeReference() {
    }

    public static String lire(String chemin) {
        try (InputStream flux = Objects.requireNonNull(MessagesDeReference.class.getResourceAsStream(chemin), "Message absent : " + chemin)) {
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }
}
