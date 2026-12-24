package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;

/**
 * Commande envoyée listée avec l'état de sa réception : {@code A_RECEVOIR}, {@code EN_COURS}, {@code RELIQUAT_ATTENDU}, {@code ATTESTEE}
 * ou {@code RELIQUAT_SOLDE} (VF-91).
 */
public record ReceptionResumeVue(CommandeVue commande, String etatReception) {

    public static final String A_RECEVOIR = "A_RECEVOIR";

    public ReceptionResumeVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(etatReception, "etatReception");
    }
}
