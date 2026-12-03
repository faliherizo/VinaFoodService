package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;

/** Enrôlement commencé : clé lisible, URL otpauth et matrice du QR (rangées de 0 et de 1). Rendu une seule fois. */
public record EnrolementReponse(String cle, String uri, List<String> qr) {

    @Override
    public String toString() {
        return "EnrolementReponse[***]";
    }
}
