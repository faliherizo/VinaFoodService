package ca.vinaitsolution.vinafoodservice.integration.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneLue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableauLu;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Contrôle d'un fichier CSV aux frontières (VF-03, ADR 0112). Le fichier entier est refusé (champ {@value #CHAMP}) s'il est vide,
 * trop volumineux, hors UTF-8, sans l'en-tête attendu ou trop long : son contenu n'est pas sûr. Chaque ligne de données est ensuite
 * lue seule : une ligne fautive porte son erreur sans arrêter la lecture, pour un rapport complet. Une valeur qui commence comme une
 * formule de tableur est refusée, jamais évaluée : réexportée, elle s'exécuterait chez le destinataire (injection de formule). Un
 * caractère de contrôle (hors tabulation) est refusé : il n'a pas sa place dans un code ou un prix. Les valeurs d'une ligne refusée
 * sont rendues pour le rapport, chaque caractère de contrôle remplacé par {@code U+FFFD} : la base refuse {@code NUL} dans un texte.
 */
public final class LecteurCsv {

    public static final int TAILLE_MAXIMALE = 1_048_576;
    public static final int LIGNES_MAXIMALES = 5_000;
    static final String CHAMP = "fichier";
    static final String VIDE = "integration.fichier.vide";
    static final String TROP_VOLUMINEUX = "integration.fichier.trop-volumineux";
    static final String ENCODAGE = "integration.fichier.encodage";
    static final String ENTETE = "integration.fichier.entete";
    static final String TROP_DE_LIGNES = "integration.fichier.trop-de-lignes";
    static final String COLONNES = "integration.ligne.colonnes";
    static final String GUILLEMETS = "integration.ligne.guillemets";
    static final String FORMULE = "integration.ligne.formule";
    static final String CARACTERE_INTERDIT = "integration.ligne.caractere-interdit";
    private static final char GUILLEMET = '"';
    private static final char MARQUE_ORDRE = '﻿';
    /** Barre verticale (DDE) et signe égal pleine chasse compris : un tableur les lit comme le début d'une formule. */
    private static final String DEBUTS_DE_FORMULE = "=+-@|＝";
    private static final char PREMIER_IMPRIMABLE = ' ';
    private static final char SUPPRESSION = '\u007F';
    private static final char REMPLACEMENT = '\uFFFD';
    private static final String CONTROLES_DE_FORMULE = "\t\r";

    private LecteurCsv() {
    }

    /**
     * @throws ValidationEchouee sur le champ {@value #CHAMP} si le fichier entier est refusé
     */
    public static TableauLu lire(byte[] contenu, List<String> colonnes) {
        return lireSelonEntetes(contenu, List.of(colonnes));
    }

    /**
     * Même contrôle, l'en-tête pouvant être l'un de ceux admis (en-têtes fr-CA et en-CA d'un gabarit de reprise, VF-29) ; ils ont
     * le même nombre de colonnes, dans le même ordre. Les valeurs suivent cet ordre ; une colonne fautive est nommée par le premier
     * en-tête admis, qui fait foi.
     *
     * @throws ValidationEchouee sur le champ {@value #CHAMP} si le fichier entier est refusé
     */
    public static TableauLu lireSelonEntetes(byte[] contenu, List<List<String>> entetes) {
        String[] lignes = texte(contenu).split("\r?\n", -1);
        char separateur = lignes[0].indexOf(';') >= 0 ? ';' : ',';
        List<String> lu = entete(lignes[0], separateur);
        if (entetes.stream().noneMatch(lu::equals)) {
            throw ValidationEchouee.surLeChamp(CHAMP, ENTETE);
        }
        List<String> colonnes = entetes.getFirst();
        List<LigneLue> lues = new ArrayList<>();
        for (int indice = 1; indice < lignes.length; indice++) {
            if (!lignes[indice].isBlank()) {
                lues.add(ligne(indice + 1, lignes[indice], separateur, colonnes));
            }
        }
        if (lues.isEmpty()) {
            throw ValidationEchouee.surLeChamp(CHAMP, VIDE);
        }
        if (lues.size() > LIGNES_MAXIMALES) {
            throw ValidationEchouee.surLeChamp(CHAMP, TROP_DE_LIGNES);
        }
        return new TableauLu(lues);
    }

    private static String texte(byte[] contenu) {
        if (contenu.length == 0) {
            throw ValidationEchouee.surLeChamp(CHAMP, VIDE);
        }
        if (contenu.length > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, TROP_VOLUMINEUX);
        }
        try {
            String texte = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(contenu)).toString();
            return texte.charAt(0) == MARQUE_ORDRE ? texte.substring(1) : texte;
        } catch (CharacterCodingException illisible) {
            throw ValidationEchouee.surLeChamp(CHAMP, ENCODAGE);
        }
    }

    /** Noms des colonnes, cités ou non ; un en-tête au guillemet non fermé n'est pas l'en-tête attendu. */
    private static List<String> entete(String ligne, char separateur) {
        return valeurs(ligne, separateur).orElse(List.of()).stream()
                .map(colonne -> colonne.strip().toLowerCase(Locale.ROOT)).toList();
    }

    private static LigneLue ligne(int numero, String ligne, char separateur, List<String> colonnes) {
        Optional<List<String>> valeurs = valeurs(ligne, separateur);
        if (valeurs.isEmpty()) {
            return new LigneLue(numero, List.of(), Optional.of(new ErreurLecture(Optional.empty(), GUILLEMETS)));
        }
        if (valeurs.get().size() != colonnes.size()) {
            return new LigneLue(numero, List.of(), Optional.of(new ErreurLecture(Optional.empty(), COLONNES)));
        }
        for (int colonne = 0; colonne < colonnes.size(); colonne++) {
            Optional<String> refus = refus(valeurs.get().get(colonne));
            if (refus.isPresent()) {
                return new LigneLue(numero, neutralisees(valeurs.get()),
                        Optional.of(new ErreurLecture(Optional.of(colonnes.get(colonne)), refus.get())));
            }
        }
        return new LigneLue(numero, valeurs.get().stream().map(String::strip).toList(), Optional.empty());
    }

    /** Code du refus d'une valeur — formule, puis caractère de contrôle — ; vide si elle est admise. */
    private static Optional<String> refus(String valeur) {
        if (estFormule(valeur)) {
            return Optional.of(FORMULE);
        }
        return valeur.chars().anyMatch(LecteurCsv::estInterdit) ? Optional.of(CARACTERE_INTERDIT) : Optional.empty();
    }

    private static List<String> neutralisees(List<String> valeurs) {
        return valeurs.stream().map(valeur -> valeur.codePoints().map(caractere -> estInterdit(caractere) ? REMPLACEMENT : caractere)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString()).toList();
    }

    /** Contrôle C0 hors tabulation, et suppression (0x7F). */
    private static boolean estInterdit(int caractere) {
        return (caractere < PREMIER_IMPRIMABLE && caractere != '\t') || caractere == SUPPRESSION;
    }

    private static boolean estFormule(String valeur) {
        String sansEspaces = valeur.strip();
        return (!valeur.isEmpty() && CONTROLES_DE_FORMULE.indexOf(valeur.charAt(0)) >= 0)
                || (!sansEspaces.isEmpty() && DEBUTS_DE_FORMULE.indexOf(sansEspaces.charAt(0)) >= 0);
    }

    /** Valeurs d'une ligne ; vide si un guillemet n'est pas fermé. Un guillemet doublé dans un champ cité vaut un guillemet. */
    private static Optional<List<String>> valeurs(String ligne, char separateur) {
        List<String> valeurs = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        boolean citee = false;
        for (int indice = 0; indice < ligne.length(); indice++) {
            char caractere = ligne.charAt(indice);
            if (citee && estGuillemetDouble(ligne, indice)) {
                courante.append(GUILLEMET);
                indice++;
            } else if (caractere == GUILLEMET) {
                citee = !citee;
            } else if (caractere == separateur && !citee) {
                valeurs.add(courante.toString());
                courante.setLength(0);
            } else {
                courante.append(caractere);
            }
        }
        valeurs.add(courante.toString());
        return citee ? Optional.empty() : Optional.of(valeurs);
    }

    private static boolean estGuillemetDouble(String ligne, int indice) {
        return ligne.charAt(indice) == GUILLEMET && indice + 1 < ligne.length() && ligne.charAt(indice + 1) == GUILLEMET;
    }
}
