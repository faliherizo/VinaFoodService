package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lots de reprise d'essai (VF-29) : données fictives. */
public final class RepriseFabrique {

    public static final Instant INSTANT = Instant.parse("2026-12-01T14:00:00Z");
    public static final Acteur AUTEUR = new Acteur("admin-essai");
    public static final TypeReprise DENREES = new TypeReprise("denrees");
    public static final byte[] FICHIER = "code;nom;categorie;unite_principale\nREP-1;Riz;CER;KG\nREP-2;Orge;???;KG\n"
            .getBytes(StandardCharsets.UTF_8);
    public static final String ERREUR = "catalogue.denree.categorie-inconnue";

    private RepriseFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    public static LotReprise.Identite identite(LocataireId locataire, int numero) {
        return new LotReprise.Identite(new LotRepriseId(UUID.randomUUID()), locataire, numero);
    }

    public static LotReprise.Depot depot() {
        return new LotReprise.Depot(new ContenuLot(DENREES, false, Optional.empty(), FICHIER), new Trace(AUTEUR, INSTANT));
    }

    public static VerdictLigne aAppliquer(int numero, String cle) {
        return new VerdictLigne(numero, StatutLigneReprise.A_APPLIQUER, cle, List.of());
    }

    public static VerdictLigne appliquee(int numero, String cle) {
        return new VerdictLigne(numero, StatutLigneReprise.APPLIQUEE, cle, List.of());
    }

    public static VerdictLigne inchangee(int numero, String cle) {
        return new VerdictLigne(numero, StatutLigneReprise.INCHANGEE, cle, List.of());
    }

    public static VerdictLigne rejetee(int numero, String cle) {
        return new VerdictLigne(numero, StatutLigneReprise.REJETEE, cle, List.of(new ErreurLecture(Optional.of("categorie"), ERREUR),
                new ErreurLecture(Optional.empty(), "integration.ligne.colonnes")));
    }

    /** Lot validé : ligne 2 à appliquer, ligne 3 rejetée (deux erreurs). */
    public static LotReprise lot(LocataireId locataire, int numero) {
        return LotReprise.valide(identite(locataire, numero), depot(), List.of(aAppliquer(2, "REP-1"), rejetee(3, "REP-2")));
    }

    public static Trace application() {
        return new Trace(AUTEUR, INSTANT.plusSeconds(60));
    }
}
