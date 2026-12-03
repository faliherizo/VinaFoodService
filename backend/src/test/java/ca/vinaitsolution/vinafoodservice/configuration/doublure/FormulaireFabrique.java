package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContraintesChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.Signature;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.TypeChamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Formulaire de test « infection de site opératoire » : un champ de chaque type. */
public final class FormulaireFabrique {

    public static final Acteur AUTEURE = new Acteur("conseillere-1");
    public static final Acteur APPROBATRICE = new Acteur("conseillere-2");
    public static final Instant LE = Instant.parse("2026-11-12T13:00:00Z");
    public static final UUID CATALOGUE = UUID.fromString("00000000-0000-4000-8000-00000000c0a1");

    private FormulaireFabrique() {
    }

    public static List<ChampFormulaire> champs() {
        return List.of(
                new ChampFormulaire("site", Map.of("fr-CA", "Site"), TypeChamp.LISTE, true,
                        new ContraintesChamp(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(CATALOGUE))),
                new ChampFormulaire("delai", Map.of("fr-CA", "Délai (jours)"), TypeChamp.NOMBRE, false,
                        new ContraintesChamp(Optional.empty(), Optional.of(BigDecimal.ZERO), Optional.of(BigDecimal.valueOf(90)), Optional.empty())),
                new ChampFormulaire("note", Map.of("fr-CA", "Note"), TypeChamp.TEXTE, false,
                        new ContraintesChamp(Optional.of(20), Optional.empty(), Optional.empty(), Optional.empty())),
                new ChampFormulaire("date", Map.of("fr-CA", "Date d'intervention"), TypeChamp.DATE, false, ContraintesChamp.AUCUNE),
                new ChampFormulaire("reprise", Map.of("fr-CA", "Reprise"), TypeChamp.BOOLEEN, false, ContraintesChamp.AUCUNE));
    }

    public static Formulaire formulaire(LocataireId locataire, String code) {
        return Formulaire.creer(new Formulaire.Identite(new FormulaireId(UUID.randomUUID()), locataire, code), Map.of("fr-CA", "ISO"), champs(),
                new Signature(AUTEURE, LE));
    }

    public static Formulaire publie(LocataireId locataire, String code) {
        Formulaire formulaire = formulaire(locataire, code);
        formulaire.publier(new Signature(APPROBATRICE, LE.plusSeconds(60)));
        return formulaire;
    }
}
