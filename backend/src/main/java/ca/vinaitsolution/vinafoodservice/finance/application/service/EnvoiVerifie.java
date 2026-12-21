package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ObjetTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;

import java.util.List;
import java.util.Objects;

/** Envoi dont chaque champ a été vérifié : nature, itinéraire dans la portée, type de charge en vigueur, lignes connues et uniques. */
public record EnvoiVerifie(NatureTransfert nature, Itineraire itineraire, TypeChargeInterneId typeCharge, List<LigneVerifiee> lignes) {

    /** Objet connu, quantité valide et lots désignés (uniques, de quantité valide, au plus la quantité de la ligne). */
    public record LigneVerifiee(ObjetTransfere objet, Quantite quantite, List<LotTransfere> lots) {

        public LigneVerifiee {
            Objects.requireNonNull(objet, "objet");
            Objects.requireNonNull(quantite, "quantite");
            lots = List.copyOf(lots);
        }

        /** Ligne sans lot désigné. */
        public LigneVerifiee(ObjetTransfere objet, Quantite quantite) {
            this(objet, quantite, List.of());
        }
    }

    public EnvoiVerifie {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(itineraire, "itineraire");
        Objects.requireNonNull(typeCharge, "typeCharge");
        lignes = List.copyOf(lignes);
    }
}
