package ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Abonnement d'une personne ou d'un rôle aux alertes (VF-50, ADR 0178) : au plus {@value #CIBLES_MAX} cibles distinctes. Il
 * décide quelles alertes valent un avis à l'abonné ; ce qu'il lit reste décidé par sa portée au moment du calcul.
 */
public final class AbonnementAlertes {

    public static final int CIBLES_MAX = 50;

    private static final Comparator<CibleAbonnement> ORDRE = Comparator.comparing(CibleAbonnement::type)
            .thenComparing(cible -> cible.site().map(Object::toString).orElse(""));

    private final LocataireId locataire;
    private final Abonne abonne;
    private final Set<CibleAbonnement> cibles;

    /** @throws IllegalArgumentException au-delà de {@value #CIBLES_MAX} cibles ou sur une cible en double */
    public AbonnementAlertes(LocataireId locataire, Abonne abonne, Collection<CibleAbonnement> cibles) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.abonne = Objects.requireNonNull(abonne, "abonne");
        this.cibles = Set.copyOf(cibles);
        if (this.cibles.size() != cibles.size()) {
            throw new IllegalArgumentException("cible en double");
        }
        if (this.cibles.size() > CIBLES_MAX) {
            throw new IllegalArgumentException("au plus " + CIBLES_MAX + " cibles");
        }
    }

    /** Abonné sans cible : il n'est avisé de rien. */
    public static AbonnementAlertes aucun(LocataireId locataire, Abonne abonne) {
        return new AbonnementAlertes(locataire, abonne, List.of());
    }

    /** L'une des cibles couvre-t-elle cette alerte ? */
    public boolean couvre(Alerte alerte) {
        return cibles.stream().anyMatch(cible -> cible.couvre(alerte));
    }

    public boolean estVide() {
        return cibles.isEmpty();
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Abonne abonne() {
        return abonne;
    }

    /** Cibles par type, puis par site (tous les sites en tête). */
    public List<CibleAbonnement> cibles() {
        return cibles.stream().sorted(ORDRE).toList();
    }
}
