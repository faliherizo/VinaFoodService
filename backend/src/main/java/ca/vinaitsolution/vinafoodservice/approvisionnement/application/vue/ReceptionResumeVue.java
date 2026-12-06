package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;

/** Commande envoyée listée avec l'état de sa réception : {@code A_RECEVOIR}, {@code EN_COURS} ou {@code ATTESTEE}. */
public record ReceptionResumeVue(CommandeVue commande, String etatReception) {

    public static final String A_RECEVOIR = "A_RECEVOIR";

    public ReceptionResumeVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(etatReception, "etatReception");
    }
}
