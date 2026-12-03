package ca.vinaitsolution.vinafoodservice.retention.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionDejaApprouvee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionRefusee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Demande de disposition des archives échues d'une catégorie clinique ou de surveillance (MT-08 c, règle 4, CA-2) : exécutée seulement
 * après l'approbation d'une autre personne, une seule fois.
 */
public final class Disposition {

    private final Demande demande;
    private Optional<Approbation> approbation;

    /** Qui a demandé quoi, et quand. */
    public record Demande(DispositionId id, LocataireId locataire, CategorieRetention categorie, Acteur demandeur, Instant le) {

        public Demande {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(categorie, "categorie");
            Objects.requireNonNull(demandeur, "demandeur");
            Objects.requireNonNull(le, "le");
        }
    }

    /** Qui a approuvé, quand, et combien d'archives ont été détruites. */
    public record Approbation(Acteur approbateur, Instant le, int volume) {

        public Approbation {
            Objects.requireNonNull(approbateur, "approbateur");
            Objects.requireNonNull(le, "le");
        }
    }

    public Disposition(Demande demande, Optional<Approbation> approbation) {
        this.demande = Objects.requireNonNull(demande, "demande");
        this.approbation = Objects.requireNonNull(approbation, "approbation");
    }

    /** Une disposition n'est demandée que pour une famille protégée (les autres archives sont détruites par la tâche planifiée). */
    public static Disposition demander(Demande demande) {
        if (!demande.categorie().famille().estProtegee()) {
            throw new DispositionRefusee(DispositionRefusee.NON_REQUISE);
        }
        return new Disposition(demande, Optional.empty());
    }

    /** Vérifie, avant toute destruction, que cette personne peut approuver : demande en attente, autre personne que le demandeur. */
    public void exigerApprobationPar(Acteur approbateur) {
        if (approbation.isPresent()) {
            throw new DispositionDejaApprouvee();
        }
        if (demande.demandeur().equals(approbateur)) {
            throw new DispositionRefusee(DispositionRefusee.MEME_PERSONNE);
        }
    }

    public void approuver(Approbation nouvelle) {
        exigerApprobationPar(nouvelle.approbateur());
        approbation = Optional.of(nouvelle);
    }

    public Demande demande() {
        return demande;
    }

    public Optional<Approbation> approbation() {
        return approbation;
    }
}
