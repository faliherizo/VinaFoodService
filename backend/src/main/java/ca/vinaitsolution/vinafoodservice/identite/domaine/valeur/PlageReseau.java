package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;
import java.util.Optional;

/**
 * Plage d'adresses en notation CIDR (EF-33, ADR 0045) : hors des plages internes de l'organisme, le second facteur est exigé. Une
 * plage trop large neutraliserait l'exigence : IPv4 au plus /8, IPv6 au plus /16 ({@code 0.0.0.0/0} et {@code ::/0} toujours
 * refusées) ; l'adresse doit être celle du réseau (aucun bit d'hôte), pour qu'une plage ne s'écrive que d'une façon.
 */
public final class PlageReseau {

    public static final String CHAMP = "plage";
    public static final String INVALIDE = "identite.reseau.plage-invalide";
    public static final String TROP_LARGE = "identite.reseau.plage-trop-large";
    static final int PREFIXE_MINIMAL_IPV4 = 8;
    static final int PREFIXE_MINIMAL_IPV6 = 16;
    private static final int BITS_PAR_OCTET = 8;
    private static final int OCTETS_IPV4 = 4;
    private static final int BITS_IPV6 = 128;
    private static final byte[] BOUCLE_IPV6 = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1};

    private final byte[] reseau;
    private final int prefixe;
    private final String texte;

    private PlageReseau(AdresseReseau adresse, int prefixe) {
        this.reseau = adresse.octets();
        this.prefixe = prefixe;
        this.texte = adresse.texte() + "/" + prefixe;
    }

    /**
     * @throws ValidationEchouee sur le champ {@value #CHAMP} : {@value #INVALIDE} si la notation est illisible ou porte des bits
     *                           d'hôte, {@value #TROP_LARGE} si le préfixe est plus court que le minimum
     */
    public static PlageReseau lire(String notation) {
        String[] parties = notation == null ? new String[0] : notation.strip().split("/", -1);
        if (parties.length != 2 || !parties[1].matches("\\d{1,3}")) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        AdresseReseau adresse = AdresseReseau.lire(parties[0]).orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, INVALIDE));
        int prefixe = Integer.parseInt(parties[1]);
        int bits = adresse.octets().length * BITS_PAR_OCTET;
        if (prefixe > bits || !estAdresseDeReseau(adresse.octets(), prefixe)) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        int minimal = adresse.octets().length == OCTETS_IPV4 ? PREFIXE_MINIMAL_IPV4 : PREFIXE_MINIMAL_IPV6;
        if (prefixe < minimal) {
            throw ValidationEchouee.surLeChamp(CHAMP, TROP_LARGE);
        }
        return new PlageReseau(adresse, prefixe);
    }

    /**
     * Les deux plages ont-elles une adresse en commun (VM-06b) ? Deux blocs CIDR se recouvrent si et seulement si leurs réseaux sont
     * égaux au plus court des deux préfixes ; deux familles différentes ne se recouvrent jamais.
     */
    public boolean chevauche(PlageReseau autre) {
        int commun = Math.min(prefixe, autre.prefixe);
        return reseau.length == autre.reseau.length && Arrays.equals(masquer(reseau, commun), masquer(autre.reseau, commun));
    }

    /** L'adresse est-elle dans cette plage ? Une adresse d'une autre famille (IPv4 contre IPv6) n'y est jamais. */
    public boolean contient(AdresseReseau adresse) {
        byte[] octets = adresse.octets();
        return octets.length == reseau.length && Arrays.equals(masquer(octets, prefixe), reseau);
    }

    /** Longueur du préfixe, en bits. */
    public int prefixe() {
        return prefixe;
    }

    public boolean estIPv4() {
        return reseau.length == OCTETS_IPV4;
    }

    /**
     * Plage d'adresses non routables sur Internet : RFC 1918 (10/8, 172.16/12, 192.168/16) et boucle locale (127/8) en IPv4 ; adresses
     * locales uniques (fc00::/7, RFC 4193) et boucle locale ({@code ::1}) en IPv6.
     */
    public boolean estPrivee() {
        int premier = Byte.toUnsignedInt(reseau[0]);
        int second = Byte.toUnsignedInt(reseau[1]);
        if (estIPv4()) {
            return premier == 10 || premier == 127 || premier == 172 && (second & 0xF0) == 16 || premier == 192 && second == 168;
        }
        return (premier & 0xFE) == 0xFC || prefixe == BITS_IPV6 && Arrays.equals(reseau, BOUCLE_IPV6);
    }

    /** Notation normalisée (adresse canonique et préfixe). */
    public String texte() {
        return texte;
    }

    private static boolean estAdresseDeReseau(byte[] octets, int prefixe) {
        return Arrays.equals(masquer(octets, prefixe), octets);
    }

    private static byte[] masquer(byte[] octets, int prefixe) {
        byte[] masque = new byte[octets.length];
        for (int rang = 0; rang < octets.length; rang++) {
            int bitsGardes = Math.clamp(prefixe - (long) rang * BITS_PAR_OCTET, 0, BITS_PAR_OCTET);
            masque[rang] = (byte) (octets[rang] & (0xFF << (BITS_PAR_OCTET - bitsGardes)));
        }
        return masque;
    }

    /** Plage de cette notation, ou rien si elle n'est pas valable (lecture d'une ligne enregistrée). */
    public static Optional<PlageReseau> lireSiValable(String notation) {
        try {
            return Optional.of(lire(notation));
        } catch (ValidationEchouee invalide) {
            return Optional.empty();
        }
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof PlageReseau plage && plage.prefixe == prefixe && Arrays.equals(plage.reseau, reseau);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(reseau) + prefixe;
    }

    @Override
    public String toString() {
        return texte;
    }
}
