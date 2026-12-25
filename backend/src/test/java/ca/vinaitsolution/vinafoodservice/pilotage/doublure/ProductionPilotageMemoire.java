package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Doublure mémoire de la production vue du pilotage : mêmes agrégats que l'adaptateur (contrat {@link ProductionPilotageContrat}). */
public final class ProductionPilotageMemoire implements ProductionPilotage {

    private final List<Ecriture<ProductionPilotageContrat.Servi>> servis = new ArrayList<>();
    private final List<Ecriture<ProductionPilotageContrat.Perdu>> pertes = new ArrayList<>();

    private record Ecriture<T>(LocataireId locataire, T fait) {
    }

    public void servir(LocataireId locataire, ProductionPilotageContrat.Servi servi) {
        servis.add(new Ecriture<>(locataire, servi));
    }

    public void perdre(LocataireId locataire, ProductionPilotageContrat.Perdu perdu) {
        pertes.add(new Ecriture<>(locataire, perdu));
    }

    @Override
    public List<MetsServiVue> servis(LocataireId locataire, CriteresFenetre fenetre) {
        Map<List<UUID>, MetsServiVue> agreges = new LinkedHashMap<>();
        servis.stream().filter(ecriture -> ecriture.locataire().equals(locataire)).map(Ecriture::fait)
                .filter(servi -> fenetre.sites().contains(servi.site()) && dans(fenetre, servi.jour()))
                .filter(servi -> !fenetre.exclus().contains(new CriteresFenetre.RepasExclu(servi.site(), servi.jour(), servi.typeRepas())))
                .forEach(servi -> agreges.merge(List.of(servi.site(), servi.typeRepas(), servi.recette()),
                        new MetsServiVue(servi.site(), servi.typeRepas(), servi.recette(), servi.nom(), servi.portions()),
                        (premier, second) -> new MetsServiVue(premier.siteId(), premier.typeRepasId(), premier.recetteId(), second.nom(),
                                premier.portions().add(second.portions()))));
        return List.copyOf(agreges.values());
    }

    @Override
    public List<PerteObjetVue> pertes(LocataireId locataire, CriteresFenetre fenetre) {
        Map<List<Object>, PerteObjetVue> agreges = new LinkedHashMap<>();
        pertes.stream().filter(ecriture -> ecriture.locataire().equals(locataire)).map(Ecriture::fait)
                .filter(perdu -> fenetre.sites().contains(perdu.site()) && dans(fenetre, perdu.jour()))
                .forEach(perdu -> agreges.merge(List.of(perdu.site(), perdu.typeRepas(), perdu.objet(), perdu.classement()), vue(perdu),
                        ProductionPilotageMemoire::cumuler));
        return List.copyOf(agreges.values());
    }

    private static PerteObjetVue vue(ProductionPilotageContrat.Perdu perdu) {
        return new PerteObjetVue(perdu.site(), perdu.typeRepas(), perdu.objet(), perdu.nom(), new PertesValorisees(perdu.valeur(),
                perdu.estUnMets() ? perdu.quantite() : BigDecimal.ZERO, perdu.estPartielle(), perdu.valeur().isEmpty() ? 1 : 0), perdu.vue());
    }

    private static PerteObjetVue cumuler(PerteObjetVue premiere, PerteObjetVue seconde) {
        PertesValorisees a = premiere.pertes();
        PertesValorisees b = seconde.pertes();
        Optional<BigDecimal> valeur = a.valeur().isEmpty() ? b.valeur() : Optional.of(a.valeur().get().add(b.valeur().orElse(BigDecimal.ZERO)));
        return new PerteObjetVue(premiere.siteId(), premiere.typeRepasId(), premiere.objetId(), premiere.nom(), new PertesValorisees(valeur,
                a.portions().add(b.portions()), a.estPartielle() || b.estPartielle(), a.nonValorisees() + b.nonValorisees()),
                premiere.classement());
    }

    private static boolean dans(CriteresFenetre fenetre, LocalDate jour) {
        return !jour.isBefore(fenetre.periode().debut()) && !jour.isAfter(fenetre.periode().fin());
    }
}
