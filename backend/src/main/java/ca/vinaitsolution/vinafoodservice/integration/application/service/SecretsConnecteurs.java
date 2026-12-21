package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretRefuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Secrets des connecteurs lus à chaud au coffre (VF-61, ADR 0188) : chaque lecture est gardée en mémoire une durée courte, paramètre
 * d'exploitation mesuré par l'horloge injectée ; passé ce délai, le coffre est relu. Une rotation au coffre est donc prise en compte sans
 * redémarrage, au plus tard à l'expiration de la lecture, et aussitôt qu'un fournisseur refuse le secret présenté.
 *
 * <p>Aucune valeur n'est journalisée ; l'affichage de ce service ne dit que le nombre de secrets gardés.
 */
public class SecretsConnecteurs {

    private final CoffreSecrets coffre;
    private final Horloge horloge;
    private final Reglages reglages;
    private final Map<Cle, Lecture> lectures = new ConcurrentHashMap<>();

    /**
     * Durée de garde d'une lecture (zéro : le coffre est lu à chaque usage) et délai minimal entre deux relectures provoquées par une
     * signature entrante refusée, qui borne les appels au coffre qu'un tiers non authentifié peut provoquer.
     */
    public record Reglages(Duration garde, Duration relectureMinimale) {

        public Reglages {
            Objects.requireNonNull(garde, "garde");
            Objects.requireNonNull(relectureMinimale, "relectureMinimale");
            if (garde.isNegative() || relectureMinimale.isNegative()) {
                throw new IllegalArgumentException("Durées des secrets négatives");
            }
        }
    }

    /** Usage d'un secret : appel authentifié qui lève {@link SecretRefuse} si le fournisseur refuse le secret présenté. */
    @FunctionalInterface
    public interface Usage<T> {
        T avec(ValeurSecrete secret);
    }

    private record Cle(LocataireId locataire, ReferenceSecret reference) {
    }

    private record Lecture(VersionsSecret versions, Instant lueLe) {

        boolean aMoinsDe(Duration duree, Instant maintenant) {
            Duration age = Duration.between(lueLe, maintenant);
            return !age.isNegative() && age.compareTo(duree) < 0;
        }
    }

    public SecretsConnecteurs(CoffreSecrets coffre, Horloge horloge, Reglages reglages) {
        this.coffre = Objects.requireNonNull(coffre, "coffre");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
    }

    /**
     * Versions du secret, lues au coffre si la dernière lecture a expiré.
     *
     * @throws EchangeEchoue secret introuvable ou coffre injoignable
     */
    public VersionsSecret versions(LocataireId locataire, ReferenceSecret reference) {
        Cle cle = new Cle(locataire, reference);
        Instant maintenant = horloge.maintenant();
        Lecture lecture = lectures.get(cle);
        if (lecture != null && lecture.aMoinsDe(reglages.garde(), maintenant)) {
            return lecture.versions();
        }
        return lire(cle, maintenant);
    }

    /**
     * Appel authentifié par la version courante. Si le fournisseur refuse le secret, il est relu au coffre une seule fois et l'appel est
     * rejoué ; un second refus remonte tel quel.
     */
    public <T> T utiliser(LocataireId locataire, ReferenceSecret reference, Usage<T> usage) {
        try {
            return usage.avec(versions(locataire, reference).courante());
        } catch (SecretRefuse refus) {
            return usage.avec(lire(new Cle(locataire, reference), horloge.maintenant()).courante());
        }
    }

    /**
     * Relecture demandée par une signature entrante refusée : rendue seulement si la dernière lecture date d'au moins le délai minimal,
     * vide sinon (le secret gardé vient d'être lu, inutile d'interroger le coffre à nouveau).
     */
    public Optional<VersionsSecret> relireSiPermis(LocataireId locataire, ReferenceSecret reference) {
        Cle cle = new Cle(locataire, reference);
        Instant maintenant = horloge.maintenant();
        Lecture lecture = lectures.get(cle);
        if (lecture != null && lecture.aMoinsDe(reglages.relectureMinimale(), maintenant)) {
            return Optional.empty();
        }
        return Optional.of(lire(cle, maintenant));
    }

    private VersionsSecret lire(Cle cle, Instant maintenant) {
        try {
            VersionsSecret versions = coffre.lire(cle.locataire(), cle.reference());
            lectures.put(cle, new Lecture(versions, maintenant));
            return versions;
        } catch (EchangeEchoue echec) {
            lectures.remove(cle);
            throw echec;
        }
    }

    @Override
    public String toString() {
        return "SecretsConnecteurs[" + lectures.size() + " secret(s) gardé(s)]";
    }
}
