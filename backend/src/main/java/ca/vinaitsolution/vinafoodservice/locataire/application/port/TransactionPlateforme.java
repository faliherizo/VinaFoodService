package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import java.util.function.Supplier;

/** Unité de travail de la console plateforme : effacement et attestation validés ensemble, ou rien (ADR 0017). */
public interface TransactionPlateforme {

    <T> T executer(Supplier<T> traitement);
}
