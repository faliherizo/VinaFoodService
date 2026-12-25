package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleCompositionJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleFigeeJpa;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Paramètres et règles figées (VF-90) ⇄ colonnes typées : une colonne par paramètre, les accords en deux listes alignées. */
public final class ReglePersistanceMappeur {

    private ReglePersistanceMappeur() {
    }

    /** Paramètres tels qu'ils s'enregistrent ; ensembles triés pour une écriture stable. */
    public static RegleCompositionJpa.Parametres colonnes(ParametresRegle parametres) {
        return new RegleCompositionJpa.Parametres(parametres.familles().stream().map(FamilleId::valeur).sorted().toList(),
                parametres.accords().stream().map(accord -> accord.premiere().valeur()).toList(),
                parametres.accords().stream().map(accord -> accord.seconde().valeur()).toList(), parametres.seuil(),
                parametres.typesRepas().stream().map(TypeRepasId::valeur).sorted().toList(),
                parametres.typesPlat().stream().map(TypePlatId::valeur).sorted().toList());
    }

    public static ParametresRegle parametres(RegleCompositionJpa.Parametres colonnes) {
        List<Accord> accords = IntStream.range(0, colonnes.accordsPremiere().size())
                .mapToObj(rang -> new Accord(new FamilleId(colonnes.accordsPremiere().get(rang)),
                        new FamilleId(colonnes.accordsSeconde().get(rang)))).toList();
        return new ParametresRegle(colonnes.familles().stream().map(FamilleId::new).collect(Collectors.toSet()), accords,
                colonnes.seuil(), colonnes.typesRepas().stream().map(TypeRepasId::new).collect(Collectors.toSet()),
                colonnes.typesPlat().stream().map(TypePlatId::new).collect(Collectors.toSet()));
    }

    /** Règle figée d'un cycle, sous cet identifiant de ligne. */
    public static RegleFigeeJpa enregistrement(UUID id, RegleFigeeJpa.Cycle cycle, RegleFigee figee) {
        RegleAppliquee regle = figee.regle();
        return new RegleFigeeJpa(new RegleFigeeJpa.Cle(cycle.locataireId(), id), cycle,
                new RegleFigeeJpa.Definition(regle.id().valeur(), figee.version(), regle.strategie().valeur(), regle.severite().name(),
                        regle.portee().map(TypeSiteId::valeur)), colonnes(regle.parametres()));
    }

    public static RegleFigee figee(RegleFigeeJpa ligne) {
        RegleFigeeJpa.Definition definition = ligne.definition();
        return new RegleFigee(new RegleAppliquee(new RegleId(definition.regleId()), new CodeStrategie(definition.strategie()),
                parametres(ligne.parametres()), Severite.valueOf(definition.severite()), definition.typeSiteId().map(TypeSiteId::new)),
                definition.version());
    }
}
