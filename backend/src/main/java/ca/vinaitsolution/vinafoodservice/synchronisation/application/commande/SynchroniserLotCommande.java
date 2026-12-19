package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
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
    public sealed interface Charge permits ConstatReception, CompteInventaire, ProductionRepas, SurplusRepas, CongelationSurplus,
            SortieCongelation, InscriptionLot {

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

    /** Portions d'un mets à un repas (VF-13, VF-40). */
    public record ProductionRepas(RegistresProductionHorsLigne.Production production) implements Charge {

        public ProductionRepas {
            Objects.requireNonNull(production, "production");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.PRODUCTION_REPAS;
        }
    }

    /** Surplus d'un repas inscrit au registre (EF-45, VF-40). */
    public record SurplusRepas(RegistresProductionHorsLigne.Surplus surplus) implements Charge {

        public SurplusRepas {
            Objects.requireNonNull(surplus, "surplus");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.SURPLUS_REPAS;
        }
    }

    /** Mise au congélateur d'un surplus (EF-44, VF-40). */
    public record CongelationSurplus(CongelationsHorsLigne.Congelation congelation) implements Charge {

        public CongelationSurplus {
            Objects.requireNonNull(congelation, "congelation");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.CONGELATION_SURPLUS;
        }
    }

    /** Sortie du congélateur d'un surplus congelé (EF-44, VF-40). */
    public record SortieCongelation(CongelationsHorsLigne.Sortie sortie) implements Charge {

        public SortieCongelation {
            Objects.requireNonNull(sortie, "sortie");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.SORTIE_CONGELATION;
        }
    }

    /** Inscription d'un lot reçu et de sa péremption (EF-34, VF-40). */
    public record InscriptionLot(LotsHorsLigne.Lot lot) implements Charge {

        public InscriptionLot {
            Objects.requireNonNull(lot, "lot");
        }

        @Override
        public TypeOperation type() {
            return TypeOperation.INSCRIPTION_LOT;
        }
    }

    public SynchroniserLotCommande {
        Objects.requireNonNull(locataire, "locataire");
        operations = List.copyOf(operations);
        Objects.requireNonNull(auteur, "auteur");
    }
}
