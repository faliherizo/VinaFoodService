package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSString;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.color.PDOutputIntent;
import org.bouncycastle.crypto.digests.SHA256Digest;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Exigences PDF/A-2b d'un document de la plateforme (ADR 0054, ADR 0055) : intention de sortie sRGB (profil du JDK) et identifiant
 * de fichier stable pour une même graine (contenu et édition). Le paquet XMP est posé par {@link StructurePdf}.
 */
public final class ArchivagePdf {

    public static final String SRGB = "sRGB IEC61966-2.1";
    private static final int OCTETS_IDENTIFIANT = 16;

    private ArchivagePdf() {
    }

    public static void appliquer(PDDocument pdf, String graine) throws IOException {
        PDOutputIntent intention = new PDOutputIntent(pdf, new ByteArrayInputStream(ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData()));
        intention.setInfo(SRGB);
        intention.setOutputCondition(SRGB);
        intention.setOutputConditionIdentifier(SRGB);
        intention.setRegistryName("http://www.color.org");
        pdf.getDocumentCatalog().addOutputIntent(intention);
        byte[] octets = graine.getBytes(StandardCharsets.UTF_8);
        SHA256Digest sha256 = new SHA256Digest();
        sha256.update(octets, 0, octets.length);
        byte[] empreinte = new byte[sha256.getDigestSize()];
        sha256.doFinal(empreinte, 0);
        COSArray identifiant = new COSArray();
        identifiant.add(new COSString(Arrays.copyOf(empreinte, OCTETS_IDENTIFIANT)));
        identifiant.add(new COSString(Arrays.copyOf(empreinte, OCTETS_IDENTIFIANT)));
        pdf.getDocument().getTrailer().setItem(COSName.ID, identifiant);
    }
}
