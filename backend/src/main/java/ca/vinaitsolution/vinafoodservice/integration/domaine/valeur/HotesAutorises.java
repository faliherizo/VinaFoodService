package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Hôtes que les connecteurs du tenant peuvent appeler (OWASP API7, SSRF ; ADR 0157) : au plus {@value #MAXIMUM} noms DNS, chacun exact
 * ({@code api.fournisseur.example}) ou couvrant ses sous-domaines ({@code *.fournisseur.example}). Vide : aucun appel sortant.
 */
public record HotesAutorises(Set<String> motifs) {

    public static final int MAXIMUM = 20;
    public static final String INVALIDE = "integration.echanges.hote-invalide";
    public static final String TROP = "integration.echanges.hotes-trop-nombreux";
    public static final String NON_AUTORISE = "integration.echanges.hote-non-autorise";
    public static final HotesAutorises AUCUN = new HotesAutorises(Set.of());
    private static final String ETIQUETTE = "[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?";
    private static final String NOM = "(\\*\\.)?" + ETIQUETTE + "(\\." + ETIQUETTE + ")*";

    public HotesAutorises {
        if (motifs.size() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("hotes", TROP);
        }
        TreeSet<String> normalises = new TreeSet<>();
        for (String motif : motifs) {
            String normalise = motif == null ? "" : motif.strip().toLowerCase(Locale.ROOT);
            if (normalise.length() > 253 || !normalise.matches(NOM)) {
                throw ValidationEchouee.surLeChamp("hotes", INVALIDE);
            }
            normalises.add(normalise);
        }
        motifs = Set.copyOf(normalises);
    }

    /** L'hôte est-il nommé exactement, ou est-il un sous-domaine d'un motif {@code *.} ? */
    public boolean permet(String hote) {
        String cherche = hote.toLowerCase(Locale.ROOT);
        return motifs.stream().anyMatch(motif -> motif.startsWith("*.") ? cherche.endsWith(motif.substring(1)) : motif.equals(cherche));
    }

    /** @throws ValidationEchouee sur le champ {@code adresse} si l'hôte de l'adresse n'est pas autorisé */
    public void exiger(AdresseConnecteur adresse) {
        if (!permet(adresse.hote())) {
            throw ValidationEchouee.surLeChamp("adresse", NON_AUTORISE);
        }
    }
}
