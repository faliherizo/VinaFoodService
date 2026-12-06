package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;
import java.util.Optional;

/**
 * Ce qu'un transfert intersites déplace (EF-54) : invariant du domaine, car il décide du stock touché et de la valorisation. Des
 * denrées sortent de l'inventaire de l'émetteur au coût moyen pondéré (ADR 0124) ; la production centralisée déplace des mets en
 * portions, valorisés au coût de revient (ADR 0135), hors inventaire.
 */
public enum NatureTransfert {
    DENREES,
    PRODUCTION_CENTRALISEE;

    public static final String NATURE_INVALIDE = "finance.transfert.nature-invalide";

    /** @throws ValidationEchouee sur {@code nature} si la saisie ne nomme aucune nature */
    public static NatureTransfert depuis(Optional<String> saisie) {
        return saisie.flatMap(texte -> Arrays.stream(values()).filter(nature -> nature.name().equals(texte)).findFirst())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nature", NATURE_INVALIDE));
    }

    /** Les denrées passent par l'inventaire des deux sites ; les mets non. */
    public boolean toucheLInventaire() {
        return this == DENREES;
    }
}
