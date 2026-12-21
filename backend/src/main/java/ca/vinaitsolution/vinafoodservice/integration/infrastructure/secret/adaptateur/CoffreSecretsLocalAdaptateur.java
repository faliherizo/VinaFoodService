package ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;

import java.util.Map;
import java.util.Optional;

/**
 * Coffre du poste et des essais (ADR 0157, 0188) : secrets fournis au démarrage par une variable d'environnement JSON
 * {@code {"<tenant>/<référence>": "<secret>"}}, la version précédente d'une rotation sous {@code <tenant>/<référence>@precedente}.
 * Jamais en base, jamais rendus ni journalisés. Ce coffre ne change pas sans redémarrage : la lecture à chaud est celle du coffre
 * d'exploitation ({@link CoffreSecretsAwsAdaptateur}).
 */
public class CoffreSecretsLocalAdaptateur implements CoffreSecrets {

    static final String PRECEDENTE = "@precedente";

    private final Map<String, String> secrets;

    public CoffreSecretsLocalAdaptateur(Map<String, String> secrets) {
        this.secrets = Map.copyOf(secrets);
    }

    @Override
    public VersionsSecret lire(LocataireId locataire, ReferenceSecret reference) {
        String cle = locataire.valeur() + "/" + reference.nom();
        ValeurSecrete courante = version(cle).orElseThrow(SecretIntrouvable::new);
        return new VersionsSecret(courante, version(cle + PRECEDENTE));
    }

    private Optional<ValeurSecrete> version(String cle) {
        return Optional.ofNullable(secrets.get(cle)).filter(secret -> !secret.isEmpty()).map(ValeurSecrete::new);
    }

    @Override
    public String toString() {
        return "CoffreSecretsLocalAdaptateur[" + secrets.size() + " secret(s)]";
    }
}
