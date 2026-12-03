package ca.vinaitsolution.vinafoodservice.identite.infrastructure.qr.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Code QR (ISO/IEC 18004) d'une URL {@code otpauth} d'enrôlement (ADR 0045) : mode octet, correction de niveau M (15 % des modules),
 * versions 1 à {@value #VERSION_MAXIMALE} (57 × 57 modules au plus, 213 octets) — l'URL compacte en exige 5 ou 6. Produit par la
 * plateforme plutôt que par une bibliothèque : une quarantaine de lignes de tables, aucune dépendance de plus pour un code qui ne sert
 * qu'à cela. Les huit masques sont essayés et le moins pénalisé est retenu (§7.8.3).
 */
public class GenerateurCodeQrAdaptateur implements GenerateurCodeQr {

    static final int VERSION_MAXIMALE = 10;
    /** Mots de correction par bloc et nombre de blocs, niveau M, versions 1 à 10 (tableau 9 de la norme). */
    private static final int[] CORRECTION_PAR_BLOC = {0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26};
    private static final int[] BLOCS = {0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5};
    private static final int MODE_OCTET = 0b0100;
    private static final int NIVEAU_M = 0b00;
    private static final int POLYNOME_FORMAT = 0x537;
    private static final int MASQUE_FORMAT = 0x5412;
    private static final int POLYNOME_VERSION = 0x1F25;
    private static final int POLYNOME_CORPS = 0x11D;
    private static final int[] REMPLISSAGE = {0xEC, 0x11};
    private static final int MASQUES = 8;

    @Override
    public List<String> matrice(String texte) {
        byte[] donnees = texte.getBytes(StandardCharsets.UTF_8);
        int version = version(donnees.length);
        Grille grille = new Grille(version);
        grille.dessinerMotifs();
        grille.placer(entrelacer(motsDeDonnees(donnees, version), version));
        int meilleur = 0;
        int penaliteMinimale = Integer.MAX_VALUE;
        for (int masque = 0; masque < MASQUES; masque++) {
            grille.masquer(masque);
            grille.dessinerFormat(masque);
            int penalite = grille.penalite();
            if (penalite < penaliteMinimale) {
                meilleur = masque;
                penaliteMinimale = penalite;
            }
            grille.masquer(masque);
        }
        grille.masquer(meilleur);
        grille.dessinerFormat(meilleur);
        return grille.rangees();
    }

    /** Plus petite version qui contient ces octets ; au-delà de la version maximale, refus (texte trop long pour l'enrôlement). */
    static int version(int octets) {
        for (int version = 1; version <= VERSION_MAXIMALE; version++) {
            if (4 + bitsDuCompte(version) + octets * Byte.SIZE <= motsDeDonneesDisponibles(version) * Byte.SIZE) {
                return version;
            }
        }
        throw new IllegalArgumentException("Texte trop long pour un code QR de version " + VERSION_MAXIMALE);
    }

    private static int bitsDuCompte(int version) {
        return version < 10 ? 8 : 16;
    }

    /** Modules disponibles pour les données et la correction (hors motifs fixes). */
    static int modulesDeDonnees(int version) {
        int resultat = (16 * version + 128) * version + 64;
        if (version >= 2) {
            int alignements = version / 7 + 2;
            resultat -= (25 * alignements - 10) * alignements - 55;
            if (version >= 7) {
                resultat -= 36;
            }
        }
        return resultat;
    }

    static int motsDeDonneesDisponibles(int version) {
        return modulesDeDonnees(version) / Byte.SIZE - CORRECTION_PAR_BLOC[version] * BLOCS[version];
    }

    /** Indicateur de mode, compte, octets, terminateur, remplissage (§7.4). */
    static byte[] motsDeDonnees(byte[] donnees, int version) {
        Bits bits = new Bits();
        bits.ajouter(MODE_OCTET, 4);
        bits.ajouter(donnees.length, bitsDuCompte(version));
        for (byte octet : donnees) {
            bits.ajouter(octet & 0xFF, Byte.SIZE);
        }
        int capacite = motsDeDonneesDisponibles(version) * Byte.SIZE;
        bits.ajouter(0, Math.min(4, capacite - bits.longueur()));
        bits.ajouter(0, (Byte.SIZE - bits.longueur() % Byte.SIZE) % Byte.SIZE);
        for (int rang = 0; bits.longueur() < capacite; rang++) {
            bits.ajouter(REMPLISSAGE[rang % 2], Byte.SIZE);
        }
        return bits.octets();
    }

    /** Blocs, mots de correction Reed-Solomon, entrelacement (§7.5, §7.6). */
    static byte[] entrelacer(byte[] donnees, int version) {
        int blocs = BLOCS[version];
        int correction = CORRECTION_PAR_BLOC[version];
        int brut = modulesDeDonnees(version) / Byte.SIZE;
        int courts = blocs - brut % blocs;
        int longueurCourte = brut / blocs;
        byte[] diviseur = diviseur(correction);
        List<byte[]> liste = new ArrayList<>();
        for (int rang = 0, debut = 0; rang < blocs; rang++) {
            int longueur = longueurCourte - correction + (rang < courts ? 0 : 1);
            byte[] bloc = new byte[longueurCourte + 1];
            System.arraycopy(donnees, debut, bloc, 0, longueur);
            debut += longueur;
            byte[] reste = reste(java.util.Arrays.copyOf(bloc, longueur), diviseur);
            System.arraycopy(reste, 0, bloc, bloc.length - correction, correction);
            liste.add(bloc);
        }
        ByteArrayOutputStream resultat = new ByteArrayOutputStream();
        for (int position = 0; position < longueurCourte + 1; position++) {
            for (int rang = 0; rang < blocs; rang++) {
                if (position != longueurCourte - correction || rang >= courts) {
                    resultat.write(liste.get(rang)[position]);
                }
            }
        }
        return resultat.toByteArray();
    }

    static byte[] diviseur(int degre) {
        byte[] resultat = new byte[degre];
        resultat[degre - 1] = 1;
        int racine = 1;
        for (int rang = 0; rang < degre; rang++) {
            for (int terme = 0; terme < degre; terme++) {
                resultat[terme] = (byte) multiplier(resultat[terme] & 0xFF, racine);
                if (terme + 1 < degre) {
                    resultat[terme] ^= resultat[terme + 1];
                }
            }
            racine = multiplier(racine, 0x02);
        }
        return resultat;
    }

    static byte[] reste(byte[] donnees, byte[] diviseur) {
        byte[] resultat = new byte[diviseur.length];
        for (byte octet : donnees) {
            int facteur = (octet ^ resultat[0]) & 0xFF;
            System.arraycopy(resultat, 1, resultat, 0, resultat.length - 1);
            resultat[resultat.length - 1] = 0;
            for (int rang = 0; rang < resultat.length; rang++) {
                resultat[rang] ^= (byte) multiplier(diviseur[rang] & 0xFF, facteur);
            }
        }
        return resultat;
    }

    /** Produit dans GF(2^8) modulo x^8 + x^4 + x^3 + x^2 + 1. */
    static int multiplier(int x, int y) {
        int produit = 0;
        for (int bit = 7; bit >= 0; bit--) {
            produit = (produit << 1) ^ ((produit >>> 7) * POLYNOME_CORPS);
            produit ^= ((y >>> bit) & 1) * x;
        }
        return produit;
    }

    /** Bits du format (niveau M, masque) protégés par BCH(15,5) et masqués (§7.9). */
    static int bitsDeFormat(int masque) {
        int donnees = NIVEAU_M << 3 | masque;
        int reste = donnees;
        for (int rang = 0; rang < 10; rang++) {
            reste = (reste << 1) ^ ((reste >>> 9) * POLYNOME_FORMAT);
        }
        return (donnees << 10 | reste) ^ MASQUE_FORMAT;
    }

    /** Bits de la version (7 et plus) protégés par BCH(18,6) (§7.10). */
    static int bitsDeVersion(int version) {
        int reste = version;
        for (int rang = 0; rang < 12; rang++) {
            reste = (reste << 1) ^ ((reste >>> 11) * POLYNOME_VERSION);
        }
        return version << 12 | reste;
    }

    /** Suite de bits, du plus significatif au moins significatif. */
    private static final class Bits {

        private final List<Boolean> valeurs = new ArrayList<>();

        void ajouter(int valeur, int longueur) {
            for (int bit = longueur - 1; bit >= 0; bit--) {
                valeurs.add(((valeur >>> bit) & 1) == 1);
            }
        }

        int longueur() {
            return valeurs.size();
        }

        byte[] octets() {
            byte[] resultat = new byte[valeurs.size() / Byte.SIZE];
            for (int rang = 0; rang < valeurs.size(); rang++) {
                resultat[rang / Byte.SIZE] |= (byte) ((valeurs.get(rang) ? 1 : 0) << (7 - rang % Byte.SIZE));
            }
            return resultat;
        }
    }

    /** Grille des modules : sombres, et réservés aux motifs fixes. */
    static final class Grille {

        private final int version;
        private final int taille;
        private final boolean[][] sombres;
        private final boolean[][] fixes;

        Grille(int version) {
            this.version = version;
            this.taille = version * 4 + 17;
            this.sombres = new boolean[taille][taille];
            this.fixes = new boolean[taille][taille];
        }

        void dessinerMotifs() {
            for (int rang = 0; rang < taille; rang++) {
                fixer(6, rang, rang % 2 == 0);
                fixer(rang, 6, rang % 2 == 0);
            }
            reperer(3, 3);
            reperer(taille - 4, 3);
            reperer(3, taille - 4);
            int[] positions = positionsAlignement();
            int dernier = positions.length - 1;
            for (int ligne = 0; ligne < positions.length; ligne++) {
                for (int colonne = 0; colonne < positions.length; colonne++) {
                    boolean estCoin = ligne == 0 && colonne == 0 || ligne == 0 && colonne == dernier || ligne == dernier && colonne == 0;
                    if (!estCoin) {
                        aligner(positions[ligne], positions[colonne]);
                    }
                }
            }
            dessinerFormat(0);
            dessinerVersion();
        }

        private int[] positionsAlignement() {
            if (version == 1) {
                return new int[0];
            }
            int nombre = version / 7 + 2;
            int pas = (version * 4 + nombre * 2 + 1) / (nombre * 2 - 2) * 2;
            int[] positions = new int[nombre];
            positions[0] = 6;
            for (int rang = nombre - 1, position = taille - 7; rang >= 1; rang--, position -= pas) {
                positions[rang] = position;
            }
            return positions;
        }

        private void reperer(int x, int y) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dx = -4; dx <= 4; dx++) {
                    int distance = Math.max(Math.abs(dx), Math.abs(dy));
                    int xx = x + dx;
                    int yy = y + dy;
                    if (xx >= 0 && xx < taille && yy >= 0 && yy < taille) {
                        fixer(xx, yy, distance != 2 && distance != 4);
                    }
                }
            }
        }

        private void aligner(int x, int y) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -2; dx <= 2; dx++) {
                    fixer(x + dx, y + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
                }
            }
        }

        void dessinerFormat(int masque) {
            int bits = bitsDeFormat(masque);
            for (int rang = 0; rang <= 5; rang++) {
                fixer(8, rang, bit(bits, rang));
            }
            fixer(8, 7, bit(bits, 6));
            fixer(8, 8, bit(bits, 7));
            fixer(7, 8, bit(bits, 8));
            for (int rang = 9; rang < 15; rang++) {
                fixer(14 - rang, 8, bit(bits, rang));
            }
            for (int rang = 0; rang < 8; rang++) {
                fixer(taille - 1 - rang, 8, bit(bits, rang));
            }
            for (int rang = 8; rang < 15; rang++) {
                fixer(8, taille - 15 + rang, bit(bits, rang));
            }
            fixer(8, taille - 8, true);
        }

        private void dessinerVersion() {
            if (version < 7) {
                return;
            }
            int bits = bitsDeVersion(version);
            for (int rang = 0; rang < 18; rang++) {
                int a = taille - 11 + rang % 3;
                int b = rang / 3;
                fixer(a, b, bit(bits, rang));
                fixer(b, a, bit(bits, rang));
            }
        }

        /** Mots en zigzag, par paires de colonnes de droite à gauche, en sautant la colonne de synchronisation (§7.7.3). */
        void placer(byte[] mots) {
            int rang = 0;
            for (int droite = taille - 1; droite >= 1; droite -= 2) {
                int colonne = droite == 6 ? 5 : droite;
                for (int vertical = 0; vertical < taille; vertical++) {
                    for (int decalage = 0; decalage < 2; decalage++) {
                        int x = colonne - decalage;
                        boolean montant = ((colonne + 1) & 2) == 0;
                        int y = montant ? taille - 1 - vertical : vertical;
                        if (!fixes[y][x] && rang < mots.length * Byte.SIZE) {
                            sombres[y][x] = bit(mots[rang >>> 3], 7 - (rang & 7));
                            rang++;
                        }
                    }
                }
                droite = colonne;
            }
        }

        /** Applique (ou retire : l'opération est son propre inverse) un des huit masques aux modules de données. */
        void masquer(int masque) {
            for (int y = 0; y < taille; y++) {
                for (int x = 0; x < taille; x++) {
                    sombres[y][x] ^= !fixes[y][x] && inverse(masque, x, y);
                }
            }
        }

        static boolean inverse(int masque, int x, int y) {
            return switch (masque) {
                case 0 -> (x + y) % 2 == 0;
                case 1 -> y % 2 == 0;
                case 2 -> x % 3 == 0;
                case 3 -> (x + y) % 3 == 0;
                case 4 -> (x / 3 + y / 2) % 2 == 0;
                case 5 -> x * y % 2 + x * y % 3 == 0;
                case 6 -> (x * y % 2 + x * y % 3) % 2 == 0;
                default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
            };
        }

        /** Pénalité du masque (§7.8.3) : suites de même couleur, carrés 2 × 2, motifs semblables aux repères, déséquilibre. */
        int penalite() {
            int total = 0;
            int sombresTotal = 0;
            for (int i = 0; i < taille; i++) {
                total += suites(i, true) + suites(i, false) + reperes(i, true) + reperes(i, false);
                for (int j = 0; j < taille; j++) {
                    sombresTotal += sombres[i][j] ? 1 : 0;
                    boolean estCarre = i + 1 < taille && j + 1 < taille && sombres[i][j] == sombres[i][j + 1]
                            && sombres[i][j] == sombres[i + 1][j] && sombres[i][j] == sombres[i + 1][j + 1];
                    total += estCarre ? 3 : 0;
                }
            }
            int surface = taille * taille;
            return total + (Math.abs(sombresTotal * 20 - surface * 10) + surface - 1) / surface * 10 - 10;
        }

        private boolean lire(int ligne, int rang, boolean horizontal) {
            return horizontal ? sombres[ligne][rang] : sombres[rang][ligne];
        }

        private int suites(int ligne, boolean horizontal) {
            int penalite = 0;
            int longueur = 1;
            for (int rang = 1; rang <= taille; rang++) {
                if (rang < taille && lire(ligne, rang, horizontal) == lire(ligne, rang - 1, horizontal)) {
                    longueur++;
                } else {
                    penalite += longueur >= 5 ? longueur - 2 : 0;
                    longueur = 1;
                }
            }
            return penalite;
        }

        private int reperes(int ligne, boolean horizontal) {
            boolean[] motif = {true, false, true, true, true, false, true};
            int penalite = 0;
            for (int debut = 0; debut + motif.length <= taille; debut++) {
                boolean concorde = true;
                for (int rang = 0; rang < motif.length && concorde; rang++) {
                    concorde = lire(ligne, debut + rang, horizontal) == motif[rang];
                }
                if (concorde && (clair(ligne, debut - 4, debut, horizontal) || clair(ligne, debut + 7, debut + 11, horizontal))) {
                    penalite += 40;
                }
            }
            return penalite;
        }

        /** Les modules de [debut, fin[ sont clairs ; hors de la grille, ils le sont (zone de silence). */
        private boolean clair(int ligne, int debut, int fin, boolean horizontal) {
            for (int rang = debut; rang < fin; rang++) {
                if (rang >= 0 && rang < taille && lire(ligne, rang, horizontal)) {
                    return false;
                }
            }
            return true;
        }

        private void fixer(int x, int y, boolean sombre) {
            sombres[y][x] = sombre;
            fixes[y][x] = true;
        }

        List<String> rangees() {
            List<String> resultat = new ArrayList<>(taille);
            for (boolean[] rangee : sombres) {
                StringBuilder texte = new StringBuilder(taille);
                for (boolean module : rangee) {
                    texte.append(module ? '1' : '0');
                }
                resultat.add(texte.toString());
            }
            return resultat;
        }

        private static boolean bit(int valeur, int rang) {
            return ((valeur >>> rang) & 1) != 0;
        }
    }
}
