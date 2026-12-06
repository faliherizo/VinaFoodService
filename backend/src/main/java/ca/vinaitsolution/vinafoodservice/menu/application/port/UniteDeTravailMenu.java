package ca.vinaitsolution.vinafoodservice.menu.application.port;

import java.util.function.Supplier;

/** Unité de travail : une décision acceptée et la modification du cycle qu'elle porte réussissent ou échouent ensemble (ADR 0143). */
public interface UniteDeTravailMenu {

    <T> T executer(Supplier<T> travail);
}
