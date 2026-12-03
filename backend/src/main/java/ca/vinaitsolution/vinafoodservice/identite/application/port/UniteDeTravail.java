package ca.vinaitsolution.vinafoodservice.identite.application.port;

import java.util.function.Supplier;

/**
 * Exécute un traitement de façon atomique (ADR 0012) : le compte local y est relu verrouillé, vérifié et réécrit sans qu'une requête
 * concurrente puisse perdre une mise à jour (échecs comptés, mot de passe redéfini). Une exception annule toutes ses écritures.
 */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> traitement);
}
