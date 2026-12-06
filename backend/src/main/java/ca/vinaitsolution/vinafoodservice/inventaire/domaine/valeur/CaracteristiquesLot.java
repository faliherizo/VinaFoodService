package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce qui identifie un lot (EF-34 ; MCD LOT) : sa date de péremption, le numéro de lot du fournisseur (≤ 40 caractères, espaces de
 * bord retirés) et le lieu de stockage où il est rangé ; chacun facultatif.
 */
public record CaracteristiquesLot(Optional<LocalDate> peremption, Optional<String> numero, Optional<LieuId> lieu) {

    public static final int NUMERO_MAX = 40;
    public static final String NUMERO_TROP_LONG = "inventaire.lot.numero-trop-long";

    /** @throws ValidationEchouee sur {@code numeroLot} au-delà de 40 caractères */
    public CaracteristiquesLot {
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(lieu, "lieu");
        numero = Objects.requireNonNull(numero, "numero").map(String::strip).filter(texte -> !texte.isEmpty());
        if (numero.map(String::length).orElse(0) > NUMERO_MAX) {
            throw ValidationEchouee.surLeChamp("numeroLot", NUMERO_TROP_LONG);
        }
    }

    /** Un lot n'existe que s'il porte une péremption ou un numéro : une entrée sans l'un ni l'autre reste hors lot. */
    public boolean estIdentifiable() {
        return peremption.isPresent() || numero.isPresent();
    }
}
