package ca.vinaitsolution.vinafoodservice.audit.domaine.valeur;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Domaine d'une commande de configuration : « module.famille.action » en minuscules et traits d'union (MT-05, règle 2). La famille
 * (« module.famille ») regroupe les versions d'un même objet.
 */
public record DomaineConfiguration(String code) {

    private static final Pattern FORME = Pattern.compile("[a-z][a-z-]*\\.[a-z][a-z-]*\\.[a-z][a-z-]*");

    public DomaineConfiguration {
        Objects.requireNonNull(code, "code");
        if (!FORME.matcher(code).matches() || code.length() > 120) {
            throw new IllegalArgumentException("domaine de configuration invalide");
        }
    }

    public String famille() {
        return code.substring(0, code.lastIndexOf('.'));
    }
}
