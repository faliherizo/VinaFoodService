package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Numéro d'une organisation partenaire dans un autre registre (numéro d'entreprise, numéro fournisseur du système comptable). */
public record NumeroExterne(String valeur) {

    static final int LONGUEUR_MAXIMALE = 50;
    static final String INVALIDE = "organisation.partenaire.numero-externe-invalide";
    private static final Pattern IMPRIMABLE = Pattern.compile("[\\p{L}\\p{N}\\p{P}\\p{Zs}]+");

    public NumeroExterne {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > LONGUEUR_MAXIMALE
                || !IMPRIMABLE.matcher(valeur.strip()).matches()) {
            throw ValidationEchouee.surLeChamp("numeroExterne", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
