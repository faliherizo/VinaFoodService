package ca.vinaitsolution.vinafoodservice.integration.application.port;

import java.util.function.Supplier;

/**
 * Une transaction par lot (VF-29) : les écritures des modules cibles s'y joignent ; une exception l'annule entière, et le lot
 * n'est alors ni appliqué ni modifié.
 */
public interface UniteDeTravailReprise {

    <T> T executer(Supplier<T> traitement);
}
