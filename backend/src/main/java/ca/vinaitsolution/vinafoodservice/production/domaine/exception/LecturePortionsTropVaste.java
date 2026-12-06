package ca.vinaitsolution.vinafoodservice.production.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Lecture des portions servies qui dépasserait sa borne (VF-17) : refus explicite, jamais une observation tronquée. */
public class LecturePortionsTropVaste extends RegleMetierViolee {

    public static final String CODE = "production.portions.lecture-trop-vaste";

    public LecturePortionsTropVaste() {
        super(CODE);
    }
}
