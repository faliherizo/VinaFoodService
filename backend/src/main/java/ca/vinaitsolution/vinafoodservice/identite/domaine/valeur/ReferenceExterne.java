package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.regex.Pattern;

/** Identifiant immuable d'une personne chez un fournisseur : émetteur et sujet externe (ADR 0036). */
public record ReferenceExterne(String emetteur, String sujet) {

    static final String INVALIDE = "identite.externe.sujet-invalide";
    private static final Pattern SUJET = Pattern.compile("[!-~]{1,200}");

    public ReferenceExterne {
        Objects.requireNonNull(emetteur, "emetteur");
        if (sujet == null || !SUJET.matcher(sujet).matches()) {
            throw ValidationEchouee.surLeChamp("sujetExterne", INVALIDE);
        }
    }

    @Override
    public String toString() {
        return "ReferenceExterne[***]";
    }
}
