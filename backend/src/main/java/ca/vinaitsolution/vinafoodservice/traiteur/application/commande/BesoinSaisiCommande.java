package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Besoin tel que saisi par le résident, à valider : type, moment, personnes, lieu, restrictions et remarques. */
public record BesoinSaisiCommande(Optional<UUID> typeTraiteurId, Moment moment, Integer personnes, Textes textes) {

    /** Jour et heure du service, à l'heure du site. */
    public record Moment(Optional<LocalDate> date, Optional<LocalTime> heure) {

        public Moment {
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(heure, "heure");
        }
    }

    /** Lieu, restrictions alimentaires et remarques saisis. */
    public record Textes(String lieu, String restrictions, String remarques) {
    }

    public BesoinSaisiCommande {
        Objects.requireNonNull(typeTraiteurId, "typeTraiteurId");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(textes, "textes");
    }
}
