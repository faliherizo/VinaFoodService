package ca.vinaitsolution.vinafoodservice.retention.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OrigineOperation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PurgeId;

import java.time.Instant;
import java.util.Objects;

/**
 * Opération consignée (MT-08 b, règle 3 ; MT-08 c, règle 3) : catégorie, date limite appliquée, volume traité (au moins une ligne),
 * moment, nature et auteur.
 */
public record Purge(PurgeId id, LocataireId locataire, CategorieRetention categorie, Instant avant, int detruites, Instant executeeLe,
                    OrigineOperation origine) {

    public Purge {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(categorie, "categorie");
        Objects.requireNonNull(avant, "avant");
        Objects.requireNonNull(executeeLe, "executeeLe");
        Objects.requireNonNull(origine, "origine");
        if (detruites < 1) {
            throw new IllegalArgumentException("une purge consignée détruit au moins une ligne");
        }
    }
}
