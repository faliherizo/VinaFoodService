package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

/** Une modification d'agrégat versionné doit nommer la version lue, jamais d'écriture aveugle (ADR 0040) : 428. */
public class VersionRequise extends ExceptionMetier {

    public static final String CODE = "commun.conflit.version-requise";

    public VersionRequise() {
        super(CODE);
    }
}
