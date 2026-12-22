package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Récepteur d'un flux du compteur (VF-77) : mémorise les nombres poussés, les battements et la fin ; peut échouer à chaque envoi. */
public final class RecepteurFluxMemoire implements FluxAvisNonLus.Recepteur {

    /** Ce qui échoue : rien, l'envoi d'un nombre, le battement, ou la fin du flux. */
    public enum Echec { AUCUN, NOMBRE, BATTEMENT, FIN }

    public final List<Long> nombres = new CopyOnWriteArrayList<>();
    public final AtomicInteger battements = new AtomicInteger();
    public final AtomicBoolean termine = new AtomicBoolean();
    private final Echec echec;

    public RecepteurFluxMemoire() {
        this(Echec.AUCUN);
    }

    public RecepteurFluxMemoire(Echec echec) {
        this.echec = echec;
    }

    @Override
    public void nonLus(long nombre) {
        echouerSi(Echec.NOMBRE);
        nombres.add(nombre);
    }

    @Override
    public void battement() {
        echouerSi(Echec.BATTEMENT);
        battements.incrementAndGet();
    }

    @Override
    public void terminer() {
        termine.set(true);
        echouerSi(Echec.FIN);
    }

    private void echouerSi(Echec attendu) {
        if (echec == attendu) {
            throw new IllegalStateException("client parti");
        }
    }
}
