package ca.vinaitsolution.vinafoodservice.locataire.application.port;

/** Empreinte SHA-256 hexadécimale d'un contenu canonique d'attestation. */
public interface EmpreinteAttestation {

    String sha256(String contenu);
}
