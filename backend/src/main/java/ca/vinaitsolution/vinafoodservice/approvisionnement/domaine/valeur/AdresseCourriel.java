package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Adresse où le fournisseur reçoit l'avis d'un bon de commande : forme simple, au plus {@value #MAXIMUM} caractères. */
public record AdresseCourriel(String valeur) {

    public static final int MAXIMUM = 254;
    public static final String INVALIDE = "approvisionnement.canal.courriel-invalide";
    private static final Pattern FORME = Pattern.compile("[^\\s@<>,;:\"()\\[\\]]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    public AdresseCourriel {
        if (valeur == null || valeur.length() > MAXIMUM || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("courriel", INVALIDE);
        }
    }
}
