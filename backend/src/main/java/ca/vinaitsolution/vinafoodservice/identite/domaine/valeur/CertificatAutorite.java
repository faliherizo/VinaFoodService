package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.List;

/**
 * Certificat de l'autorité de certification de l'établissement (PEM, un ou plusieurs) : seule confiance accordée au serveur LDAPS de
 * l'organisme (ADR 0045) — jamais le magasin de la JVM, jamais « tout accepter ». Chaque certificat doit être celui d'une AC
 * ({@code basicConstraints}) ; 64 Kio au plus. Une clé privée collée par erreur est refusée et n'est jamais conservée.
 */
public final class CertificatAutorite {

    public static final String CHAMP = "certificatAutorite";
    public static final String INVALIDE = "identite.annuaire.certificat-invalide";
    static final int LONGUEUR_MAXIMALE = 65_536;
    private static final String DEBUT = "-----BEGIN CERTIFICATE-----";

    private final String pem;
    private final List<X509Certificate> certificats;

    private CertificatAutorite(String pem, List<X509Certificate> certificats) {
        this.pem = pem;
        this.certificats = certificats;
    }

    /** @throws ValidationEchouee sur {@value #CHAMP} si le texte n'est pas une suite de certificats X.509 d'AC en PEM */
    public static CertificatAutorite lire(String pem) {
        if (pem == null || pem.length() > LONGUEUR_MAXIMALE || !pem.strip().startsWith(DEBUT) || pem.contains("PRIVATE KEY")) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        List<X509Certificate> certificats = decoder(pem.strip());
        if (certificats.isEmpty() || certificats.stream().anyMatch(certificat -> certificat.getBasicConstraints() < 0)) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        return new CertificatAutorite(pem.strip(), certificats);
    }

    private static List<X509Certificate> decoder(String pem) {
        try {
            Collection<? extends java.security.cert.Certificate> lus = CertificateFactory.getInstance("X.509")
                    .generateCertificates(new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII)));
            return lus.stream().filter(X509Certificate.class::isInstance).map(X509Certificate.class::cast).toList();
        } catch (CertificateException illisible) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    public String pem() {
        return pem;
    }

    public List<X509Certificate> certificats() {
        return certificats;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof CertificatAutorite certificat && certificat.pem.equals(pem);
    }

    @Override
    public int hashCode() {
        return pem.hashCode();
    }

    @Override
    public String toString() {
        return "CertificatAutorite[" + certificats.size() + " certificat(s)]";
    }
}
