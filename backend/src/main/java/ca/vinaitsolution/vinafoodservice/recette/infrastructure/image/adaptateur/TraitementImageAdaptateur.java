package ca.vinaitsolution.vinafoodservice.recette.infrastructure.image.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.image.OrientationExif;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Normalisation par ImageIO (ADR 0117). Les dimensions se lisent dans l'en-tête, métadonnées ignorées, avant tout décodage ;
 * l'image décodée est redessinée orientée et réduite sur une toile neuve, puis réencodée sans métadonnées (JPEG 0,85 sur fond
 * blanc, PNG avec sa transparence). Les flux restent en mémoire : aucun fichier temporaire. Le nombre de normalisations
 * simultanées est borné (cloison) : au-delà de l'attente, l'ajout est refusé en 503 plutôt que d'épuiser la mémoire.
 */
public class TraitementImageAdaptateur implements TraitementImage {

    static final String SATUREE = "recette.photo.capacite-depassee";
    private static final float QUALITE_JPEG = 0.85f;

    private final Semaphore permis;
    private final Duration attente;

    public TraitementImageAdaptateur(int simultanes, Duration attente) {
        this(new Semaphore(simultanes), attente);
    }

    TraitementImageAdaptateur(Semaphore permis, Duration attente) {
        this.permis = permis;
        this.attente = attente;
    }

    @Override
    public ImageNormalisee normaliser(byte[] octets, FormatImage format) {
        if (!acquerir()) {
            throw new CapaciteDepassee(SATUREE, Duration.ofSeconds(1));
        }
        try {
            return normaliserSousPermis(octets, format);
        } finally {
            permis.release();
        }
    }

    private boolean acquerir() {
        try {
            return permis.tryAcquire(attente.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static ImageNormalisee normaliserSousPermis(byte[] octets, FormatImage format) {
        BufferedImage decodee = decoder(octets, format);
        int orientation = format == FormatImage.JPEG ? OrientationExif.lire(octets) : OrientationExif.NORMALE;
        BufferedImage redessinee = redessiner(decodee, orientation, format);
        return new ImageNormalisee(format, encoder(redessinee, format),
                new DimensionsImage(redessinee.getWidth(), redessinee.getHeight()));
    }

    private static BufferedImage decoder(byte[] octets, FormatImage format) {
        ImageReader lecteur = ImageIO.getImageReadersByFormatName(nom(format)).next();
        try (ImageInputStream entree = new MemoryCacheImageInputStream(new ByteArrayInputStream(octets))) {
            lecteur.setInput(entree, true, true);
            DimensionsImage annoncees = new DimensionsImage(lecteur.getWidth(0), lecteur.getHeight(0));
            if (!annoncees.estAdmissible()) {
                throw ValidationEchouee.surLeChamp(DimensionsImage.CHAMP, DimensionsImage.INVALIDES);
            }
            return lecteur.read(0, sousEchantillonnage(lecteur, annoncees));
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException | IllegalStateException illisible) {
            throw ValidationEchouee.surLeChamp(DimensionsImage.CHAMP, ILLISIBLE);
        } finally {
            lecteur.dispose();
        }
    }

    /**
     * Une ligne et une colonne sur {@code pas} seulement : l'image décodée garde au moins le côté stocké, mais jamais plus du double,
     * et la mémoire du décodage reste bornée même pour 40 millions de pixels.
     */
    private static ImageReadParam sousEchantillonnage(ImageReader lecteur, DimensionsImage annoncees) {
        int pas = Math.max(1, Math.max(annoncees.largeur(), annoncees.hauteur()) / COTE_MAXIMAL);
        ImageReadParam parametres = lecteur.getDefaultReadParam();
        parametres.setSourceSubsampling(pas, pas, 0, 0);
        return parametres;
    }

    private static BufferedImage redessiner(BufferedImage source, int orientation, FormatImage format) {
        DimensionsImage orientee = new DimensionsImage(source.getWidth(), source.getHeight());
        orientee = orientation >= 5 ? orientee.tournees() : orientee;
        DimensionsImage cible = orientee.reduites(COTE_MAXIMAL);
        BufferedImage toile = new BufferedImage(cible.largeur(), cible.hauteur(),
                format == FormatImage.JPEG ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
        Graphics2D pinceau = toile.createGraphics();
        try {
            pinceau.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            pinceau.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            if (format == FormatImage.JPEG) {
                pinceau.setColor(Color.WHITE);
                pinceau.fillRect(0, 0, cible.largeur(), cible.hauteur());
            }
            pinceau.scale((double) cible.largeur() / orientee.largeur(), (double) cible.hauteur() / orientee.hauteur());
            pinceau.transform(Orientations.transformation(orientation, source.getWidth(), source.getHeight()));
            pinceau.drawImage(source, 0, 0, null);
        } finally {
            pinceau.dispose();
        }
        return toile;
    }

    private static byte[] encoder(BufferedImage image, FormatImage format) {
        ImageWriter ecrivain = ImageIO.getImageWritersByFormatName(nom(format)).next();
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream flux = new MemoryCacheImageOutputStream(sortie)) {
            ecrivain.setOutput(flux);
            ImageWriteParam parametres = ecrivain.getDefaultWriteParam();
            if (format == FormatImage.JPEG) {
                parametres.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                parametres.setCompressionQuality(QUALITE_JPEG);
            }
            ecrivain.write(null, new IIOImage(image, null, null), parametres);
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        } finally {
            ecrivain.dispose();
        }
        return sortie.toByteArray();
    }

    private static String nom(FormatImage format) {
        return format == FormatImage.JPEG ? "jpeg" : "png";
    }

    /** Transformations des huit orientations EXIF, de l'image décodée vers l'image droite. */
    static final class Orientations {

        private Orientations() {
        }

        static AffineTransform transformation(int orientation, int largeur, int hauteur) {
            return switch (orientation) {
                case 2 -> new AffineTransform(-1, 0, 0, 1, largeur, 0);
                case 3 -> new AffineTransform(-1, 0, 0, -1, largeur, hauteur);
                case 4 -> new AffineTransform(1, 0, 0, -1, 0, hauteur);
                case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
                case 6 -> new AffineTransform(0, 1, -1, 0, hauteur, 0);
                case 7 -> new AffineTransform(0, -1, -1, 0, hauteur, largeur);
                case 8 -> new AffineTransform(0, -1, 1, 0, 0, largeur);
                default -> new AffineTransform();
            };
        }
    }
}
