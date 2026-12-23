package ca.vinaitsolution.vinafoodservice.incident.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementClos;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.FacteursDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.StatutEvenement;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Événement de sécurité d'un tenant (ST-12 a, CT-10.15.04) : six rubriques complétées au fil de l'enquête, clos par un rapport
 * post-événement, puis immuable.
 */
public final class EvenementSecurite {

    private final Origine origine;
    private Rubriques rubriques;
    private Optional<Cloture> cloture;

    /**
     * Identifiant, tenant, nature, acteur en cause (sujet technique), moment du signalement et facteurs de la détection (absents pour
     * un événement consigné avant leur publication, ADR 0196).
     */
    public record Origine(EvenementSecuriteId id, LocataireId locataire, NatureEvenement nature, String acteurEnCause, Instant signaleLe,
                          Optional<FacteursDetection> facteurs) {

        public Origine {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(acteurEnCause, "acteurEnCause");
            Objects.requireNonNull(signaleLe, "signaleLe");
            Objects.requireNonNull(facteurs, "facteurs");
        }
    }

    /** Rapport post-événement et moment de la clôture. */
    public record Cloture(RapportPostEvenement rapport, Instant closLe) {

        public Cloture {
            Objects.requireNonNull(rapport, "rapport");
            Objects.requireNonNull(closLe, "closLe");
        }
    }

    public EvenementSecurite(Origine origine, Rubriques rubriques, Optional<Cloture> cloture) {
        this.origine = Objects.requireNonNull(origine, "origine");
        this.rubriques = Objects.requireNonNull(rubriques, "rubriques");
        this.cloture = Objects.requireNonNull(cloture, "cloture");
    }

    public static EvenementSecurite signaler(Origine origine, Rubriques rubriques) {
        return new EvenementSecurite(origine, rubriques, Optional.empty());
    }

    public void completer(Rubriques completees) {
        verifierOuvert();
        rubriques = Objects.requireNonNull(completees, "completees");
    }

    public void clore(Cloture definitive) {
        verifierOuvert();
        cloture = Optional.of(definitive);
    }

    public StatutEvenement statut() {
        return cloture.isPresent() ? StatutEvenement.CLOS : StatutEvenement.OUVERT;
    }

    private void verifierOuvert() {
        if (cloture.isPresent()) {
            throw new EvenementClos();
        }
    }

    public Origine origine() {
        return origine;
    }

    public Rubriques rubriques() {
        return rubriques;
    }

    public Optional<Cloture> cloture() {
        return cloture;
    }
}
