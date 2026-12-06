package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Lot de saisies de la tablette à rejouer dans l'ordre (VF-15, ADR 0102) ; chacune porte sa clé d'idempotence. */
public record SynchroniserLotCommande(LocataireId locataire, List<OperationSaisie> operations, Acteur auteur) {

    /** Au plus {@value #OPERATIONS_MAX} saisies par lot. */
    public static final int OPERATIONS_MAX = 100;

    /** Saisie de la tablette : clé générée par le client, instant de la saisie (horloge de la tablette), contenu. */
    public record OperationSaisie(OperationId id, Instant saisieLe, Charge charge) {

        public OperationSaisie {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(saisieLe, "saisieLe");
            Objects.requireNonNull(charge, "charge");
        }
    }

    /** Contenu d'une saisie, selon son type. */
    public sealed interface Charge permits ConstatReception, CompteInventaire {

        TypeOperation type();
    }

    /** Constat d'un article reçu (VF-10). */
    public record ConstatReception(ReceptionsHorsLigne.Constat constat) implements Charge {

        public ConstatReception {
            Objects.requireNonNull(constat, "constat");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.CONSTAT_RECEPTION;
        }
    }

    /** Compte d'une denrée à une prise d'inventaire (VF-11). */
    public record CompteInventaire(ComptesHorsLigne.Compte compte) implements Charge {

        public CompteInventaire {
            Objects.requireNonNull(compte, "compte");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.COMPTE_INVENTAIRE;
        }
    }

    public SynchroniserLotCommande {
        Objects.requireNonNull(locataire, "locataire");
        operations = List.copyOf(operations);
        Objects.requireNonNull(auteur, "auteur");
    }
}
