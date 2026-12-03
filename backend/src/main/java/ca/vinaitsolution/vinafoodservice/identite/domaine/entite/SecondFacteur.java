package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongFunction;
import java.util.stream.LongStream;

/**
 * Second facteur TOTP d'une personne (RFC 6238, EF-33, ADR 0045). Invariants : un code n'est accepté que pour le pas courant ± 1
 * (dérive d'horloge) et pour un pas strictement postérieur au dernier accepté — le même code n'ouvre jamais deux sessions (ASVS
 * V2.8.4) ; au-delà de {@value #ECHECS_TOLERES} codes faux consécutifs, chaque essai attend un délai qui double (borné à 15 min).
 * En attente d'enrôlement, il n'authentifie personne.
 */
public final class SecondFacteur {

    public static final long PERIODE_SECONDES = 30;
    static final int ECHECS_TOLERES = 5;
    static final Duration DELAI_MAXIMAL = Duration.ofMinutes(15);
    static final int FENETRE = 1;

    private final LocataireId locataire;
    private final UtilisateurId utilisateur;
    private final SecretChiffre secret;
    private Etat etat;

    /** Actif ou en attente d'enrôlement, dernier pas accepté, échecs, fin du délai, instant d'activation. */
    public record Etat(boolean estActif, long dernierPas, int echecs, Optional<Instant> essaiPermisLe, Optional<Instant> activeLe) {

        public Etat {
            Objects.requireNonNull(essaiPermisLe, "essaiPermisLe");
            Objects.requireNonNull(activeLe, "activeLe");
            if (dernierPas < 0 || echecs < 0) {
                throw new IllegalArgumentException("Compteurs négatifs");
            }
        }
    }

    public SecondFacteur(LocataireId locataire, UtilisateurId utilisateur, SecretChiffre secret, Etat etat) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.utilisateur = Objects.requireNonNull(utilisateur, "utilisateur");
        this.secret = Objects.requireNonNull(secret, "secret");
        this.etat = Objects.requireNonNull(etat, "etat");
    }

    /** Enrôlement commencé : secret neuf, en attente du premier code. */
    public static SecondFacteur enAttente(LocataireId locataire, UtilisateurId utilisateur, SecretChiffre secret) {
        return new SecondFacteur(locataire, utilisateur, secret, new Etat(false, 0, 0, Optional.empty(), Optional.empty()));
    }

    /** Pas TOTP de cet instant (temps Unix / 30 s). */
    public static long pas(Instant instant) {
        return Math.floorDiv(instant.getEpochSecond(), PERIODE_SECONDES);
    }

    public boolean estEnAttente(Instant maintenant) {
        return etat.essaiPermisLe().filter(maintenant::isBefore).isPresent();
    }

    /**
     * Vérifie un code TOTP et consigne l'issue : succès = pas retenu (rejeu impossible), échecs remis à zéro ; échec compté. Pendant
     * le délai d'attente, tout code est refusé sans être évalué.
     *
     * @param codeDuPas code attendu pour un pas donné (calcul HMAC fait hors du domaine)
     */
    public boolean verifier(String code, Instant maintenant, LongFunction<String> codeDuPas) {
        Optional<Long> accepte = estEnAttente(maintenant) ? Optional.empty() : pasAccepte(code, pas(maintenant), codeDuPas);
        accepte.ifPresentOrElse(this::reussir, () -> echouer(maintenant));
        return accepte.isPresent();
    }

    /** Premier code juste de l'enrôlement : le second facteur devient actif ; ce pas ne servira pas une seconde fois. */
    public boolean activer(String code, Instant maintenant, LongFunction<String> codeDuPas) {
        Optional<Long> accepte = pasAccepte(code, pas(maintenant), codeDuPas);
        accepte.ifPresent(pas -> etat = new Etat(true, pas, 0, Optional.empty(), Optional.of(maintenant)));
        return accepte.isPresent();
    }

    /** Code de secours juste (vérifié contre son empreinte hors du domaine) : les échecs sont remis à zéro. */
    public void reussirParCodeDeSecours() {
        etat = new Etat(etat.estActif(), etat.dernierPas(), 0, Optional.empty(), etat.activeLe());
    }

    /** Code de secours faux : compté comme un code faux. */
    public void echouerParCodeDeSecours(Instant maintenant) {
        echouer(maintenant);
    }

    private Optional<Long> pasAccepte(String code, long courant, LongFunction<String> codeDuPas) {
        byte[] saisi = code.getBytes(StandardCharsets.US_ASCII);
        return LongStream.rangeClosed(courant - FENETRE, courant + FENETRE).filter(pas -> pas > etat.dernierPas())
                .filter(pas -> MessageDigest.isEqual(codeDuPas.apply(pas).getBytes(StandardCharsets.US_ASCII), saisi))
                .boxed().findFirst();
    }

    private void reussir(long pas) {
        etat = new Etat(etat.estActif(), pas, 0, Optional.empty(), etat.activeLe());
    }

    private void echouer(Instant maintenant) {
        int echecs = etat.echecs() + 1;
        Optional<Instant> essaiPermisLe = echecs < ECHECS_TOLERES ? Optional.empty()
                : Optional.of(maintenant.plus(CompteLocal.delai(echecs - ECHECS_TOLERES, DELAI_MAXIMAL)));
        etat = new Etat(etat.estActif(), etat.dernierPas(), echecs, essaiPermisLe, etat.activeLe());
    }

    public LocataireId locataire() {
        return locataire;
    }

    public UtilisateurId utilisateur() {
        return utilisateur;
    }

    public SecretChiffre secret() {
        return secret;
    }

    public Etat etat() {
        return etat;
    }
}
