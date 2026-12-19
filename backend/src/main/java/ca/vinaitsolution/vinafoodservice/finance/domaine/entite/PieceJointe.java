package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PiecesJointesCloses;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PlafondPiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ContenuPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * Pièce jointe d'une demande de crédit ou de charge (VF-41, EF-43 ; ADR 0169) : bon de livraison, photo du produit, courriel du
 * fournisseur. Ajout seul — une pièce n'est ni remplacée ni retirée, pour que la demande garde la trace de ce qui a été présenté —, au
 * plus {@value #PLAFOND} par demande, et plus aucune une fois la demande refusée ou réglée.
 */
public record PieceJointe(LocataireId locataire, DemandeId demande, PieceJointeId id, Fichier fichier, Depot depot) {

    public static final int PLAFOND = 5;
    private static final Set<EtatAjustement> CLOSES = Set.of(EtatAjustement.REFUSEE, EtatAjustement.REGLEE);

    /** Nom affiché, format reconnu, taille en octets et empreinte SHA-256. */
    public record Fichier(NomPieceJointe nom, FormatPieceJointe format, int taille, String empreinte) {

        public Fichier {
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(format, "format");
            Objects.requireNonNull(empreinte, "empreinte");
        }
    }

    /** Qui a déposé la pièce, et quand. */
    public record Depot(Acteur par, Instant le) {

        public Depot {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }
    }

    public PieceJointe {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fichier, "fichier");
        Objects.requireNonNull(depot, "depot");
    }

    /** Contexte d'un ajout : la demande, son état et le nombre de pièces déjà jointes. */
    public record Demande(LocataireId locataire, DemandeId id, EtatAjustement etat, long jointes) {

        /**
         * Admet le fichier et joint la pièce à la demande.
         *
         * @throws PiecesJointesCloses si la demande est refusée ou réglée
         * @throws PlafondPiecesJointes si la demande porte déjà {@value #PLAFOND} pièces
         * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si le nom ou le fichier n'est pas admis
         */
        public PieceJointe joindre(PieceJointeId piece, NomPieceJointe nom, byte[] octets, Depot depot) {
            if (CLOSES.contains(etat)) {
                throw new PiecesJointesCloses();
            }
            if (jointes >= PLAFOND) {
                throw new PlafondPiecesJointes();
            }
            FormatPieceJointe format = ContenuPieceJointe.admettre(octets);
            return new PieceJointe(locataire, id, piece, new Fichier(nom, format, octets.length, ContenuPieceJointe.empreinte(octets)), depot);
        }
    }
}
