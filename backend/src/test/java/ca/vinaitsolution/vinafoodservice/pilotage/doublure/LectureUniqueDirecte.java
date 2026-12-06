package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;

import java.util.function.Supplier;

/** Double de la transaction unique d'une lecture composée (ADR 0163) : exécute la lecture et compte les lectures ouvertes. */
public final class LectureUniqueDirecte implements LectureUniquePilotage {

    private int lectures;

    @Override
    public <T> T lire(Supplier<T> lecture) {
        lectures++;
        return lecture.get();
    }

    public int lectures() {
        return lectures;
    }
}
