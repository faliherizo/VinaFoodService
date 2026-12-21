package ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.InvalidRequestException;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

import java.util.Objects;
import java.util.Optional;

/**
 * Coffre d'exploitation : AWS Secrets Manager, interrogé au moment de l'usage (VF-61, ADR 0188). Le secret d'un connecteur se nomme
 * {@code <préfixe>/<tenant>/<référence>} : le préfixe est celui de l'environnement, auquel la politique IAM de la tâche limite la
 * lecture ; la référence ne peut contenir ni barre oblique ni {@code ..} ({@link ReferenceSecret}), un tenant n'atteint donc que les
 * siens. Version courante {@value #COURANTE} ; version précédente {@value #PRECEDENTE}, tant que la rotation la garde.
 *
 * <p>Un secret inconnu, supprimé ou marqué pour suppression est introuvable ; toute autre erreur du coffre ou du réseau (accès refusé,
 * limitation, délai) le rend injoignable. Ni le nom ni le message du coffre ne sont repris.
 */
public class CoffreSecretsAwsAdaptateur implements CoffreSecrets {

    static final String COURANTE = "AWSCURRENT";
    static final String PRECEDENTE = "AWSPREVIOUS";

    private final SecretsManagerClient client;
    private final String prefixe;

    public CoffreSecretsAwsAdaptateur(SecretsManagerClient client, String prefixe) {
        this.client = Objects.requireNonNull(client, "client");
        if (prefixe == null || prefixe.isBlank() || prefixe.endsWith("/")) {
            throw new IllegalArgumentException("Préfixe des secrets des connecteurs invalide");
        }
        this.prefixe = prefixe;
    }

    @Override
    public VersionsSecret lire(LocataireId locataire, ReferenceSecret reference) {
        String nom = prefixe + "/" + locataire.valeur() + "/" + reference.nom();
        ValeurSecrete courante = version(nom, COURANTE).orElseThrow(SecretIntrouvable::new);
        return new VersionsSecret(courante, version(nom, PRECEDENTE));
    }

    private Optional<ValeurSecrete> version(String nom, String etiquette) {
        try {
            String valeur = client.getSecretValue(demande -> demande.secretId(nom).versionStage(etiquette)).secretString();
            return Optional.ofNullable(valeur).filter(secret -> !secret.isEmpty()).map(ValeurSecrete::new);
        } catch (ResourceNotFoundException | InvalidRequestException absent) {
            return Optional.empty();
        } catch (SdkException injoignable) {
            throw new CoffreInjoignable();
        }
    }

    @Override
    public String toString() {
        return "CoffreSecretsAwsAdaptateur[" + prefixe + "]";
    }
}
