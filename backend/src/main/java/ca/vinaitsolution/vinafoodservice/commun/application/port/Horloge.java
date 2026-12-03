package ca.vinaitsolution.vinafoodservice.commun.application.port;

import java.time.Instant;
import java.time.LocalDate;

/** Seule source du temps du domaine et de l'application (tests déterministes, normes §3.2). */
public interface Horloge {

    Instant maintenant();

    LocalDate aujourdhui();
}
