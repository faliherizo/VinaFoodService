package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne du bottin : la recette, son état, ses numéros de version active et de brouillon, et, pour la version affichée (l'active,
 * sinon le brouillon), ses portions de base, s'il est un gabarit (EF-02 : son coût varie selon les composantes choisies, VF-88), les
 * denrées de ses ingrédients et ses allergènes calculés.
 */
public record RecetteResumeVue(Identification identification, Versions versions, int portionsBase, boolean estGabarit, List<UUID> denrees,
                               List<AllergenePresenceVue> allergenes) {

    /** Recette et type de plat. */
    public record Identification(UUID id, String nom, UUID typePlatId) {
    }

    /** Numéros de la version active et du brouillon. */
    public record Versions(Optional<Integer> active, Optional<Integer> brouillon) {

        public EtatRecette etat() {
            return EtatRecette.de(active, brouillon);
        }
    }

    public RecetteResumeVue {
        denrees = List.copyOf(denrees);
        allergenes = List.copyOf(allergenes);
    }

    public RecetteResumeVue avecAllergenes(List<AllergenePresenceVue> calcules) {
        return new RecetteResumeVue(identification, versions, portionsBase, estGabarit, denrees, calcules);
    }
}
