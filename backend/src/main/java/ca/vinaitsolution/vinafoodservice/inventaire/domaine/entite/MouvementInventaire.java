package ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;

import java.util.Objects;

/**
 * Mouvement du journal de l'inventaire (EF-33, ADR 0123) : écrit une fois, jamais modifié ni supprimé ; on corrige par un nouveau
 * mouvement motivé. La quantité est signée selon la nature et tenue dans l'unité principale de la denrée ; sa valeur est figée.
 */
public record MouvementInventaire(MouvementId id, Ecriture ecriture, DemandeMouvement demande, Valorisation valorisation) {

    public static final String MOTIF_REQUIS = "inventaire.motif.inconnu";

    /**
     * @throws ValidationEchouee sur {@code quantite} si son signe contredit la nature, sur {@code motifId} pour un ajustement sans
     *                           motif ni origine
     */
    public MouvementInventaire {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ecriture, "ecriture");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(valorisation, "valorisation");
        if (!demande.nature().admet(demande.quantite())) {
            throw ValidationEchouee.surLeChamp("quantite", BornesQuantite.QUANTITE_INVALIDE);
        }
        DemandeMouvement.Justification justification = demande.justification();
        if (demande.nature() == NatureMouvement.AJUSTEMENT && justification.motif().isEmpty() && justification.origine().isEmpty()) {
            throw ValidationEchouee.surLeChamp("motifId", MOTIF_REQUIS);
        }
    }
}
