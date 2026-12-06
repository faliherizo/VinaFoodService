package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Bon de commande rendu : numéro (nom du fichier) et octets du PDF. */
public record DocumentBonVue(String numero, byte[] contenu) {

    public DocumentBonVue {
        Objects.requireNonNull(numero, "numero");
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof DocumentBonVue document && numero.equals(document.numero)
                && Arrays.equals(contenu, document.contenu);
    }

    @Override
    public int hashCode() {
        return 31 * numero.hashCode() + Arrays.hashCode(contenu);
    }

    @Override
    public String toString() {
        return "DocumentBonVue[" + numero + ", " + contenu.length + " octets]";
    }
}
