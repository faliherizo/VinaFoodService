package ca.vinaitsolution.vinafoodservice.synchronisation.application.port;

import java.util.function.Supplier;

/** Unité de travail d'une saisie rejouée : réservation de sa clé et écriture du module cible réussissent ou échouent ensemble. */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> travail);
}
