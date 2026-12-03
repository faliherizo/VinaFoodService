package ca.vinaitsolution.vinafoodservice.support;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Certificats d'ESSAI générés à l'exécution (jamais versionnés) : une autorité de certification, un certificat de serveur LDAPS signé
 * par elle (localhost, 127.0.0.1), une autre autorité, étrangère, et un certificat qui n'est pas celui d'une AC.
 */
public final class CertificatsEssai {

    private static final AtomicLong NUMEROS = new AtomicLong(1);
    private static final Duration VALIDITE = Duration.ofDays(2);

    /** Paire de clés et certificat, en PEM. */
    public record Identite(KeyPair cles, X509Certificate certificat) {

        public String certificatPem() {
            return pem("CERTIFICATE", encode(certificat));
        }

        public String clePriveePem() {
            return pem("PRIVATE KEY", cles.getPrivate().getEncoded());
        }
    }

    private CertificatsEssai() {
    }

    /** Autorité de certification d'essai. */
    public static Identite autorite(String nom) {
        KeyPair cles = paire();
        return new Identite(cles, signer(builder(new X500Name("CN=" + nom), new X500Name("CN=" + nom), cles), cles, true, null));
    }

    /** Certificat de serveur pour localhost, 127.0.0.1 et les autres noms DNS donnés, signé par l'autorité. */
    public static Identite serveur(Identite autorite, String... autresNoms) {
        KeyPair cles = paire();
        X509v3CertificateBuilder construction = builder(new X500Name(autorite.certificat().getSubjectX500Principal().getName()),
                new X500Name("CN=localhost"), cles);
        GeneralName[] noms = new GeneralName[2 + autresNoms.length];
        noms[0] = new GeneralName(GeneralName.dNSName, "localhost");
        noms[1] = new GeneralName(GeneralName.iPAddress, "127.0.0.1");
        for (int rang = 0; rang < autresNoms.length; rang++) {
            noms[2 + rang] = new GeneralName(GeneralName.dNSName, autresNoms[rang]);
        }
        return new Identite(cles, signer(construction, autorite.cles(), false, new GeneralNames(noms)));
    }

    private static X509v3CertificateBuilder builder(X500Name emetteur, X500Name sujet, KeyPair cles) {
        Instant maintenant = Instant.now();
        return new JcaX509v3CertificateBuilder(emetteur, BigInteger.valueOf(NUMEROS.getAndIncrement()),
                Date.from(maintenant.minus(Duration.ofHours(1))), Date.from(maintenant.plus(VALIDITE)), sujet, cles.getPublic());
    }

    private static X509Certificate signer(X509v3CertificateBuilder construction, KeyPair signataire, boolean estAutorite,
                                          GeneralNames noms) {
        try {
            construction.addExtension(Extension.basicConstraints, true, new BasicConstraints(estAutorite));
            construction.addExtension(Extension.keyUsage, true, new KeyUsage(estAutorite
                    ? KeyUsage.keyCertSign | KeyUsage.cRLSign : KeyUsage.digitalSignature | KeyUsage.keyEncipherment));
            if (noms != null) {
                construction.addExtension(Extension.subjectAlternativeName, false, noms);
            }
            ContentSigner signature = new JcaContentSignerBuilder("SHA256withRSA").build(signataire.getPrivate());
            return new JcaX509CertificateConverter().getCertificate(construction.build(signature));
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

    private static KeyPair paire() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
            generateur.initialize(2048);
            return generateur.generateKeyPair();
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

    private static byte[] encode(X509Certificate certificat) {
        try {
            return certificat.getEncoded();
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

    private static String pem(String type, byte[] octets) {
        return "-----BEGIN " + type + "-----\n" + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(octets)
                + "\n-----END " + type + "-----\n";
    }
}
