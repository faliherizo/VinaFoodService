package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Catégorie budgétaire où le tenant porte le coût de ses services de traiteur servis (ADR 0176) : au réalisé du site
 * ({@code CONSOMMATION}, par défaut), à son engagé ({@code ENGAGEMENT}), ou nulle part ({@code AUCUNE} : le coût reste consigné et
 * visible sur la demande, rien n'est imputé). Stratégie sélectionnable, pas une référence fonctionnelle (ADR 0005).
 */
public enum CategorieImputation {
    CONSOMMATION,
    ENGAGEMENT,
    AUCUNE;

    public static final String CHAMP = "categorie";
    public static final String INVALIDE = "traiteur.imputation.categorie-invalide";

    /** Le coût d'un service de cette catégorie est-il imputé au budget ? */
    public boolean estImputee() {
        return this != AUCUNE;
    }

    /** @throws ValidationEchouee sur {@value #CHAMP} si la saisie est absente ou inconnue */
    public static CategorieImputation lire(String saisie) {
        return Arrays.stream(values()).filter(categorie -> categorie.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, INVALIDE));
    }
}
