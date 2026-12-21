package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;

/**
 * Coffre des secrets des connecteurs, interrogé au moment de l'usage (VF-61, ADR 0188) : un secret se désigne par le tenant et le nom
 * de sa référence ; un tenant ne peut atteindre que les siens.
 *
 * <p>Contrat commun (suites de contrat, LSP) : rend la version courante et, si le coffre la garde, la précédente ; un nom inconnu, un
 * secret vide ou d'un autre tenant lève {@link SecretIntrouvable} ; un coffre qui ne répond pas, refuse l'accès ou rend une erreur lève
 * {@link CoffreInjoignable}. Aucune implémentation ne journalise ni ne garde la valeur d'un secret ; la mise en cache est l'affaire de
 * l'appelant.
 */
public interface CoffreSecrets {

    VersionsSecret lire(LocataireId locataire, ReferenceSecret reference);
}
