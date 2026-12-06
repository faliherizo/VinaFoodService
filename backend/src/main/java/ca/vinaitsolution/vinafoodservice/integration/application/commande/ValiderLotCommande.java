package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** Nouveau lot de reprise déposé (EF-59) : type de données, option d'activation et fichier, tels que reçus. */
public record ValiderLotCommande(LocataireId locataire, Depot depot, Acteur auteur) {

    /** Type de données (« denrees », « prix », « recettes », « inventaire »…), activation des recettes reprises et octets reçus. */
    public record Depot(Optional<String> type, boolean activer, byte[] fichier) {

        public Depot {
            Objects.requireNonNull(type, "type");
            fichier = fichier.clone();
        }

        @Override
        public byte[] fichier() {
            return fichier.clone();
        }

        @Override
        public boolean equals(Object autre) {
            return autre instanceof Depot depot && type.equals(depot.type) && activer == depot.activer
                    && Arrays.equals(fichier, depot.fichier);
        }

        @Override
        public int hashCode() {
            return Objects.hash(type, activer, Arrays.hashCode(fichier));
        }

        @Override
        public String toString() {
            return "Depot[" + type + ", " + fichier.length + " octets]";
        }
    }
}
