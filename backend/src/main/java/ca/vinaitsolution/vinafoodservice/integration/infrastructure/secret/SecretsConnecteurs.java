package ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;

import java.util.Map;
import java.util.Optional;

/**
 * Secrets des connecteurs, fournis par le coffre de l'exploitation (ADR 0157) et indexés par {@code <tenant>/<référence>} : un tenant ne
 * peut désigner que les siens. Jamais en base, jamais rendus par l'API, jamais journalisés ni dans un {@code toString()}.
 */
public class SecretsConnecteurs {

    private final Map<String, String> secrets;

    public SecretsConnecteurs(Map<String, String> secrets) {
        this.secrets = Map.copyOf(secrets);
    }

    /** Secret de cette référence pour ce tenant ; à ne remettre qu'à l'appel ou à la vérification de signature. */
    public Optional<String> secret(LocataireId locataire, ReferenceSecret reference) {
        return Optional.ofNullable(secrets.get(locataire.valeur() + "/" + reference.nom())).filter(secret -> !secret.isEmpty());
    }

    @Override
    public String toString() {
        return "SecretsConnecteurs[" + secrets.size() + " secret(s)]";
    }
}
