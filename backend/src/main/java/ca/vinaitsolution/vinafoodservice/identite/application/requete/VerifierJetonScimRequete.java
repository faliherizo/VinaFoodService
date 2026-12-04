package ca.vinaitsolution.vinafoodservice.identite.application.requete;

/** Jeton porteur présenté au point SCIM, tel quel ({@code <tenant>.<secret>}). */
public record VerifierJetonScimRequete(String porteur) {

    @Override
    public String toString() {
        return "VerifierJetonScimRequete[***]";
    }
}
