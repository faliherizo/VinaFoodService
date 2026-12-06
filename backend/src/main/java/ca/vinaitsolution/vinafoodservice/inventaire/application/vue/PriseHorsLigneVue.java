package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Prise d'inventaire en cours téléchargée sur la tablette (VF-15) : ses lignes, et pour chacune le compte inscrit et son instant. */
public record PriseHorsLigneVue(UUID priseId, Instant commenceeLe, List<LigneHorsLigne> lignes) {

    /** Denrée à compter, son unité principale, le compte inscrit (unité principale) et l'instant de ce compte. */
    public record LigneHorsLigne(UUID denreeId, String denreeNom, UUID uniteId, Optional<BigDecimal> quantite,
                                 Optional<Instant> compteeLe) {

        public LigneHorsLigne {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(compteeLe, "compteeLe");
        }
    }

    public PriseHorsLigneVue {
        Objects.requireNonNull(priseId, "priseId");
        Objects.requireNonNull(commenceeLe, "commenceeLe");
        lignes = List.copyOf(lignes);
    }
}
