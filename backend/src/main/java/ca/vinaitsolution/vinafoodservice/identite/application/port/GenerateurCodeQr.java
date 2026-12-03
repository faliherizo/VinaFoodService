package ca.vinaitsolution.vinafoodservice.identite.application.port;

import java.util.List;

/** Code QR d'un texte court (URL {@code otpauth}) : matrice carrée, une chaîne de '0' et de '1' par rangée, sans zone de silence. */
public interface GenerateurCodeQr {

    List<String> matrice(String texte);
}
