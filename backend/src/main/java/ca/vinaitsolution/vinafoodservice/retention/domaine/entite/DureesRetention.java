package ca.vinaitsolution.vinafoodservice.retention.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Durées de conservation du tenant, en jours, par catégorie (MT-08 b, règle 1 ; MT-08 c, règle 2) : durée active, puis durée
 * d'archivage facultative ; aucune par défaut, chacune dans ses bornes.
 */
public record DureesRetention(LocataireId locataire, Map<CategorieRetention, Integer> durees, Map<CategorieRetention, Integer> archivages) {

    public DureesRetention {
        Objects.requireNonNull(locataire, "locataire");
        durees = Map.copyOf(durees);
        archivages = Map.copyOf(archivages);
        if (durees.entrySet().stream().anyMatch(entree -> !entree.getKey().admet(entree.getValue()))
                || archivages.values().stream().anyMatch(jours -> !CategorieRetention.admetArchivage(jours))) {
            throw new IllegalArgumentException("durée hors bornes");
        }
    }

    /** Durées actives seulement, sans archivage (MT-08 b). */
    public DureesRetention(LocataireId locataire, Map<CategorieRetention, Integer> durees) {
        this(locataire, durees, Map.of());
    }

    public static DureesRetention aucune(LocataireId locataire) {
        return new DureesRetention(locataire, Map.of());
    }

    /**
     * Date avant laquelle la catégorie quitte les données actives, ou rien si le tenant n'a pas fixé sa durée et que la catégorie
     * n'en porte aucune par défaut (règle 2).
     */
    public Optional<Instant> limite(CategorieRetention categorie, Instant maintenant) {
        return Optional.ofNullable(durees.get(categorie)).or(categorie::parDefaut)
                .map(jours -> maintenant.minus(Duration.ofDays(jours)));
    }

    /** Date avant laquelle une archive de la catégorie est échue, ou rien sans durée d'archivage (MT-08 c, règle 2). */
    public Optional<Instant> limiteArchive(CategorieRetention categorie, Instant maintenant) {
        return Optional.ofNullable(archivages.get(categorie)).map(jours -> maintenant.minus(Duration.ofDays(jours)));
    }

    /** Vrai : les données échues sont archivées (famille protégée, ou durée d'archivage fixée) ; sinon détruites (MT-08 b). */
    public boolean archive(CategorieRetention categorie) {
        return categorie.famille().estProtegee() || archivages.containsKey(categorie);
    }
}
