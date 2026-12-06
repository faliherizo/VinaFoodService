package ca.vinaitsolution.vinafoodservice.finance.domaine.service;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Contrôle d'une ligne de facture (EF-43 ; ADR 0147) : comparée au prix de référence à la date de livraison et à la quantité reçue.
 * L'écart se décompose en prix (quantité facturée × (facturé − convenu)) et en quantité ((facturée − reçue) × convenu). Une composante
 * est tolérée quand elle tient dans la tolérance en dollars du tenant, ou, pour le prix, dans la tolérance en pourcentage (celle du
 * contrat s'il fixe le prix, sinon celle du tenant). Sans réception attestée, le contrôle est suspendu ; sans prix, il est impossible.
 */
public final class ControlePrix {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final ToleranceEcart tolerance;

    public ControlePrix(ToleranceEcart tolerance) {
        this.tolerance = Objects.requireNonNull(tolerance, "tolerance");
    }

    public LigneControlee controler(LigneFacture ligne, ReceptionConstatee reception, Optional<PrixReference> reference) {
        BigDecimal pourcentage = reference.flatMap(PrixReference::tolerancePourcentage).orElse(tolerance.pourcentage());
        if (!reception.estAttestee()) {
            return sansFacteurs(ligne, StatutLigneControlee.SUSPENDU, pourcentage);
        }
        if (reference.isEmpty()) {
            return sansFacteurs(ligne, StatutLigneControlee.SANS_PRIX, pourcentage);
        }
        PrixReference prix = reference.get();
        BigDecimal recue = reception.recue(ligne.denree());
        BigDecimal ecartPrix = auCent(ligne.quantite().multiply(ligne.prix().subtract(prix.prix())));
        BigDecimal ecartQuantite = auCent(ligne.quantite().subtract(recue).multiply(prix.prix()));
        FacteursEcart facteurs = new FacteursEcart(new FacteursEcart.Prix(prix.prix(), prix.source(), ligne.prix()),
                new FacteursEcart.Quantites(ligne.quantite(), recue), ecartPrix, ecartQuantite);
        BigDecimal retenu = (estPrixTolere(ligne, prix, pourcentage) ? BigDecimal.ZERO : ecartPrix)
                .add(estTolere(ecartQuantite) ? BigDecimal.ZERO : ecartQuantite);
        return new LigneControlee(ligne, statut(ecartPrix.add(ecartQuantite), ecartPrix, retenu), Optional.of(facteurs), pourcentage,
                retenu.signum() == 0 ? ecartPrix.add(ecartQuantite) : retenu);
    }

    private static StatutLigneControlee statut(BigDecimal brut, BigDecimal ecartPrix, BigDecimal retenu) {
        if (retenu.signum() != 0) {
            return StatutLigneControlee.EN_ECART;
        }
        return brut.signum() == 0 && ecartPrix.signum() == 0 ? StatutLigneControlee.CONFORME : StatutLigneControlee.SOUS_LE_SEUIL;
    }

    private boolean estPrixTolere(LigneFacture ligne, PrixReference prix, BigDecimal pourcentage) {
        BigDecimal ecartUnitaire = ligne.prix().subtract(prix.prix()).abs();
        return ecartUnitaire.multiply(CENT).compareTo(prix.prix().multiply(pourcentage)) <= 0
                || estTolere(ligne.quantite().multiply(ecartUnitaire));
    }

    private boolean estTolere(BigDecimal ecart) {
        return auCent(ecart.abs()).compareTo(tolerance.montant()) <= 0;
    }

    private static LigneControlee sansFacteurs(LigneFacture ligne, StatutLigneControlee statut, BigDecimal pourcentage) {
        return new LigneControlee(ligne, statut, Optional.empty(), pourcentage, BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT));
    }

    private static BigDecimal auCent(BigDecimal valeur) {
        return valeur.setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }
}
