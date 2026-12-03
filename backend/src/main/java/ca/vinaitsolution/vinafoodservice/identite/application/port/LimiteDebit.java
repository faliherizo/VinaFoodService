package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;

import java.time.Duration;
import java.util.Optional;

/** Limite de débit en fenêtre glissante (API4:2023) : la demande est comptée si elle est permise. */
public interface LimiteDebit {

    /** Vide si la demande est permise (et comptée), sinon le délai avant la prochaine demande permise. */
    Optional<Duration> consommer(CleDebit cle);
}
