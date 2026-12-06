package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Site émetteur et site bénéficiaire d'un transfert : deux sites distincts du tenant. */
public record Itineraire(SiteId emetteur, SiteId beneficiaire) {

    public static final String MEME_SITE = "finance.transfert.meme-site";

    /** @throws ValidationEchouee sur {@code siteBeneficiaireId} si le bénéficiaire est l'émetteur */
    public Itineraire {
        Objects.requireNonNull(emetteur, "emetteur");
        Objects.requireNonNull(beneficiaire, "beneficiaire");
        if (emetteur.equals(beneficiaire)) {
            throw ValidationEchouee.surLeChamp("siteBeneficiaireId", MEME_SITE);
        }
    }
}
