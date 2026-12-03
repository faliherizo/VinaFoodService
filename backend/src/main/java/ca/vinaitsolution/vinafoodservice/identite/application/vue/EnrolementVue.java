package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.List;

/** Enrôlement commencé : clé lisible (Base32 groupée), URL {@code otpauth} et sa matrice QR. Rendu une seule fois. */
public record EnrolementVue(String cle, String uri, List<String> qr) {

    public EnrolementVue {
        qr = List.copyOf(qr);
    }

    @Override
    public String toString() {
        return "EnrolementVue[***]";
    }
}
