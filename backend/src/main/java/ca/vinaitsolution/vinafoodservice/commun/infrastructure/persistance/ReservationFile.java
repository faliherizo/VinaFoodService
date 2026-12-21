package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

/**
 * Réservation d'un lot de file sans SQL natif (ADR 0189) : avec {@code LockModeType.PESSIMISTIC_WRITE}, l'indication
 * {@value #DELAI_VERROU} à {@value #SAUTER_TENUES} fait sauter les lignes qu'une autre instance tient déjà. Hibernate l'écrit dans la
 * langue du SGBD ({@code FOR UPDATE SKIP LOCKED}, {@code READPAST}).
 */
public final class ReservationFile {

    public static final String DELAI_VERROU = "jakarta.persistence.lock.timeout";
    /** Valeur de {@code org.hibernate.Timeouts.SKIP_LOCKED_MILLI}, en texte pour servir dans une annotation. */
    public static final String SAUTER_TENUES = "-2";

    private ReservationFile() {
    }
}
