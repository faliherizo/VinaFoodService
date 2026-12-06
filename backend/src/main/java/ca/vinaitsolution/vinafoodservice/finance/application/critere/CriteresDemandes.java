package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Filtre d'une liste de demandes : état, fournisseur (imposé pour un fournisseur rattaché, qui ne voit jamais un brouillon) et sites
 * de la portée (aucun : tout le tenant).
 */
public record CriteresDemandes(Optional<EtatAjustement> etat, Optional<FournisseurId> fournisseur, Optional<Set<SiteId>> sites,
                               boolean sansBrouillons) {

    public static final String ETAT_INVALIDE = "finance.demande.etat-invalide";

    public CriteresDemandes {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(fournisseur, "fournisseur");
        sites = sites.map(Set::copyOf);
    }

    /** @throws ValidationEchouee sur {@code etat} si la saisie ne nomme aucun état */
    public static Optional<EtatAjustement> etat(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(EtatAjustement.values()).filter(etat -> etat.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }
}
