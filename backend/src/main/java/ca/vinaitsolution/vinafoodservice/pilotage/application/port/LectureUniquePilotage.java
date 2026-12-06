package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import java.util.function.Supplier;

/**
 * Une lecture composée, une transaction (VF-34b, ADR 0163) : les ports publiés lus par une lecture composée du pilotage (alertes,
 * anomalies, tableau de bord, rapports) se joignent à une seule transaction en lecture seule, sur une seule connexion, sous le même
 * tenant ; rien n'y est jamais écrit. Un port qui échoue n'éteint pas la lecture : la source ou l'indicateur en cause est annoncé
 * indisponible, les autres restent servis.
 */
public interface LectureUniquePilotage {

    <T> T lire(Supplier<T> lecture);
}
