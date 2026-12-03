package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Objects;
import java.util.Set;

/**
 * Aiguille un jeton vers le décodeur de son émetteur (ST-14) : un émetteur listé → décodeur du fournisseur d'identité ; tout autre
 * jeton (sans émetteur ou d'un autre) → décodeur par défaut. L'émetteur lu avant vérification ne sert qu'à choisir le décodeur, qui
 * vérifie ensuite la signature et l'émetteur lui-même.
 */
public class DecodeurParEmetteur implements JwtDecoder {

    private final Set<String> emetteurs;
    private final JwtDecoder fournisseur;
    private final JwtDecoder defaut;

    public DecodeurParEmetteur(Set<String> emetteurs, JwtDecoder fournisseur, JwtDecoder defaut) {
        this.emetteurs = Set.copyOf(emetteurs);
        this.fournisseur = Objects.requireNonNull(fournisseur, "fournisseur");
        this.defaut = Objects.requireNonNull(defaut, "defaut");
    }

    @Override
    public Jwt decode(String jeton) {
        return emetteurs.contains(LectureEmetteur.lire(jeton)) ? fournisseur.decode(jeton) : defaut.decode(jeton);
    }
}
