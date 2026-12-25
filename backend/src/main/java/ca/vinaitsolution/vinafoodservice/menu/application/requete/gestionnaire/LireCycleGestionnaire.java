package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleLuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Un cycle, ses journées d'exception, ses repas et sa validation, avec le nom et le type de plat de ses mets encore actifs (VF-08,
 * CA-12) et le nom affiché des personnes qui l'ont soumis, décidé ou créé, lu par le port publié de l'annuaire (VF-90 ; au plus trois
 * lectures) ; vide s'il est inconnu, d'un autre tenant ou d'un site hors portée.
 */
public class LireCycleGestionnaire {

    private final CycleMenusLecture lecture;
    private final MetsMenu mets;
    private final PorteeUtilisateur portee;
    private final AnnuaireAuteurs annuaire;

    public LireCycleGestionnaire(CycleMenusLecture lecture, MetsMenu mets, PorteeUtilisateur portee, AnnuaireAuteurs annuaire) {
        this.lecture = lecture;
        this.mets = mets;
        this.portee = portee;
        this.annuaire = annuaire;
    }

    public Optional<CycleLuVue> traiter(LireCycleRequete requete) {
        return lecture.cycle(requete.locataire(), requete.cycle())
                .filter(detail -> portee.autorise(PermissionMenu.LIRE.code(), detail.cycle().siteId().toString()))
                .map(detail -> new CycleLuVue(detail, actifs(requete, detail), noms(requete, detail)));
    }

    /** Nom affiché de chaque personne nommée par le cycle ; une personne sans compte n'y figure pas. */
    private Map<String, String> noms(LireCycleRequete requete, CycleDetailVue detail) {
        Map<String, String> noms = new HashMap<>();
        Stream.of(detail.validation().soumisPar(), detail.validation().decidePar(), detail.suivi().lignee().creeePar())
                .flatMap(Optional::stream).distinct()
                .forEach(sujet -> annuaire.nomAffiche(requete.locataire(), new Acteur(sujet)).ifPresent(nom -> noms.put(sujet, nom)));
        return noms;
    }

    private Map<UUID, MetsVue> actifs(LireCycleRequete requete, CycleDetailVue detail) {
        Set<RecetteId> servis = detail.repas().stream().flatMap(repas -> repas.choix().stream()).map(RecetteId::new)
                .collect(Collectors.toSet());
        if (servis.isEmpty()) {
            return Map.of();
        }
        return mets.actifs(requete.locataire(), servis).entrySet().stream()
                .collect(Collectors.toMap(entree -> entree.getKey().valeur(), Map.Entry::getValue));
    }
}
