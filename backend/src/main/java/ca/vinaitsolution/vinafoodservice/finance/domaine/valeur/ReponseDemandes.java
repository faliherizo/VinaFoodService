package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CanalRepondantRefuse;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Qui peut répondre à une demande émise, donnée du tenant (ADR 0005, ADR 0174) : l'acheteur seul (consignation), le fournisseur seul
 * (portail), ou l'un et l'autre (défaut, tant que la question Q-31 reste ouverte).
 */
public enum ReponseDemandes {
    ACHETEUR(Set.of(CanalRepondant.CONSIGNEE)),
    FOURNISSEUR(Set.of(CanalRepondant.PORTAIL_FOURNISSEUR)),
    LES_DEUX(Set.of(CanalRepondant.CONSIGNEE, CanalRepondant.PORTAIL_FOURNISSEUR));

    public static final String INVALIDE = "finance.controle.reponse-demandes-invalide";
    public static final ReponseDemandes PAR_DEFAUT = LES_DEUX;

    private final Set<CanalRepondant> canaux;

    ReponseDemandes(Set<CanalRepondant> canaux) {
        this.canaux = canaux;
    }

    /**
     * Valeur saisie ; absente : le défaut.
     *
     * @throws ValidationEchouee sur {@code reponseDemandes} pour une valeur inconnue
     */
    public static ReponseDemandes de(Optional<String> saisie) {
        if (saisie.isEmpty()) {
            return PAR_DEFAUT;
        }
        return Arrays.stream(values()).filter(valeur -> valeur.name().equals(saisie.get())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("reponseDemandes", INVALIDE));
    }

    /** @throws CanalRepondantRefuse si le tenant n'admet pas les réponses par ce canal */
    public void exigerPermis(CanalRepondant canal) {
        if (!canaux.contains(canal)) {
            throw new CanalRepondantRefuse();
        }
    }
}
