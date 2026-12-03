package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;

import java.util.HexFormat;

/**
 * Doublure du hachage, mêmes garanties observables qu'Argon2id (suite de contrat) : un sel différent à chaque empreinte, aucune trace
 * du mot de passe en clair ; compte les vérifications factices (temps constant).
 */
public final class HachageMotDePasseFactice implements HachageMotDePasse {

    private int sels;
    private int factices;

    @Override
    public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
        sels++;
        return new EmpreinteMotDePasse(sels + "$" + empreinte(sels, motDePasse));
    }

    @Override
    public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
        String[] parties = empreinte.valeur().split("\\$", 2);
        return parties.length == 2 && parties[1].equals(empreinte(Integer.parseInt(parties[0]), motDePasse));
    }

    @Override
    public void verifierFactice(MotDePasse motDePasse) {
        factices++;
    }

    public int factices() {
        return factices;
    }

    private static String empreinte(int sel, MotDePasse motDePasse) {
        return HexFormat.of().formatHex((sel + ":" + motDePasse.reveler()).getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .chars().map(caractere -> caractere ^ 1).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}
