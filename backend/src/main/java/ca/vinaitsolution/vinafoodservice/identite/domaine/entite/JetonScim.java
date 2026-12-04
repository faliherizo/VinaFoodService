package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;

import java.time.Instant;
import java.util.Objects;

/** Jeton SCIM d'un tenant : au plus un actif, seule son empreinte est conservée (ADR 0111). */
public record JetonScim(LocataireId locataire, EmpreinteJetonScim empreinte, Instant emisLe) {

    public JetonScim {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(empreinte, "empreinte");
        Objects.requireNonNull(emisLe, "emisLe");
    }

    public static JetonScim emettre(LocataireId locataire, SecretScim secret, Instant maintenant) {
        return new JetonScim(locataire, EmpreinteJetonScim.de(secret), maintenant);
    }

    public boolean authentifie(SecretScim secret) {
        return empreinte.correspond(secret);
    }
}
