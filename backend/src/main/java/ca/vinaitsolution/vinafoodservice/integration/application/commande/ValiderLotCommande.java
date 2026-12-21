package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** Nouveau lot de reprise déposé (EF-59) : type de données, option d'activation et fichier, tels que reçus. */
public record ValiderLotCommande(LocataireId locataire, Depot depot, Acteur auteur) {

    /**
     * Type de données (« denrees », « prix », « recettes », « inventaire »…), activation des recettes reprises, date d'ouverture et octets
     * reçus.
     */
    public record Depot(Optional<String> type, boolean activer, Optional<LocalDate> dateOuverture, byte[] fichier) {

        public Depot {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(dateOuverture, "dateOuverture");
            fichier = fichier.clone();
        }

        @Override
        public byte[] fichier() {
            return fichier.clone();
        }

        @Override
        public boolean equals(Object autre) {
            return autre instanceof Depot depot && type.equals(depot.type) && activer == depot.activer
                    && dateOuverture.equals(depot.dateOuverture) && Arrays.equals(fichier, depot.fichier);
        }

        @Override
        public int hashCode() {
            return Objects.hash(type, activer, dateOuverture, Arrays.hashCode(fichier));
        }

        @Override
        public String toString() {
            return "Depot[" + type + ", " + fichier.length + " octets]";
        }
    }
}
