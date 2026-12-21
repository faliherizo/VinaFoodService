package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

/** Le verrou applicatif est resté tenu par une autre transaction au-delà de l'attente admise. */
public class VerrouIndisponible extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public VerrouIndisponible(CleVerrou cle, Throwable cause) {
        super("Verrou applicatif encore tenu : " + cle.valeur(), cause);
    }
}
