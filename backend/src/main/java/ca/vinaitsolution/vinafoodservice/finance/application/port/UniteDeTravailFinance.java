package ca.vinaitsolution.vinafoodservice.finance.application.port;

import java.util.function.Supplier;

/**
 * Unité de travail d'une écriture de transfert (ADR 0134) : le transfert, la jambe d'inventaire et la charge interne réussissent ou
 * échouent ensemble.
 */
public interface UniteDeTravailFinance {

    <T> T executer(Supplier<T> travail);
}
