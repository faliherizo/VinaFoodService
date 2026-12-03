package ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Argon2id (ADR 0039) : sel de 16 octets, empreinte de 32 octets, parallélisme 1, mémoire 19 Mio, 2 itérations — paramètres minimaux
 * recommandés par l'OWASP. Chaque calcul, vérification factice comprise, prend un des permis en nombre fixe (API4:2023) : au-delà, la
 * demande attend brièvement puis est refusée (503) au lieu d'épuiser la mémoire ; le refus ne dépend pas du compte visé.
 */
public class HachageMotDePasseAdaptateur implements HachageMotDePasse {

    static final int SEL = 16;
    static final int EMPREINTE = 32;
    static final int PARALLELISME = 1;
    static final int MEMOIRE_KIO = 19 * 1024;
    static final int ITERATIONS = 2;
    static final String SATURE = "identite.connexion.capacite-depassee";
    private static final String FACTICE = "factice-pour-temps-constant";

    private final Argon2PasswordEncoder encodeur;
    private final Semaphore permis;
    private final Duration attente;
    private final String empreinteFactice;

    public HachageMotDePasseAdaptateur(int calculsSimultanes, Duration attente) {
        this(new Argon2PasswordEncoder(SEL, EMPREINTE, PARALLELISME, MEMOIRE_KIO, ITERATIONS), new Semaphore(calculsSimultanes), attente);
    }

    HachageMotDePasseAdaptateur(Argon2PasswordEncoder encodeur, Semaphore permis, Duration attente) {
        this.encodeur = Objects.requireNonNull(encodeur, "encodeur");
        this.permis = Objects.requireNonNull(permis, "permis");
        this.attente = Objects.requireNonNull(attente, "attente");
        this.empreinteFactice = encodeur.encode(FACTICE);
    }

    @Override
    public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
        return new EmpreinteMotDePasse(avecPermis(() -> encodeur.encode(motDePasse.reveler())));
    }

    @Override
    public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
        return avecPermis(() -> encodeur.matches(motDePasse.reveler(), empreinte.valeur()));
    }

    @Override
    public void verifierFactice(MotDePasse motDePasse) {
        avecPermis(() -> encodeur.matches(motDePasse.reveler(), empreinteFactice));
    }

    private <T> T avecPermis(Supplier<T> calcul) {
        if (!acquerir()) {
            throw new CapaciteDepassee(SATURE, Duration.ofSeconds(1));
        }
        try {
            return calcul.get();
        } finally {
            permis.release();
        }
    }

    private boolean acquerir() {
        try {
            return permis.tryAcquire(attente.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
