package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

/** Numéro de version d'un agrégat modifiable (verrou optimiste, ADR 0040) : 0 à la création, +1 à chaque modification. */
public record VersionAgregat(long numero) {

    public static final VersionAgregat INITIALE = new VersionAgregat(0);

    public VersionAgregat {
        if (numero < 0) {
            throw new IllegalArgumentException("Version négative");
        }
    }

    /** @throws ArithmeticException au-delà de {@link Long#MAX_VALUE} : jamais de retour silencieux à une version antérieure */
    public VersionAgregat suivante() {
        return new VersionAgregat(Math.addExact(numero, 1));
    }
}
