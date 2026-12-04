package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Doublure du port vers le module organisation : des organisations du tenant et les sites qu'elles desservent aujourd'hui. */
public final class OrganisationsPartenairesFixes implements OrganisationsPartenaires {

    private final Map<LocataireId, Map<UUID, Set<UUID>>> sites = new HashMap<>();
    private final Map<LocataireId, Set<UUID>> fournisseurs = new HashMap<>();

    public void inscrire(LocataireId locataire, UUID organisation, Set<UUID> desservis) {
        sites.computeIfAbsent(locataire, cle -> new HashMap<>()).put(organisation, Set.copyOf(desservis));
    }

    /** Inscrit un fournisseur du tenant : aucun site desservi. */
    public void inscrireFournisseur(LocataireId locataire, UUID fournisseur) {
        inscrire(locataire, fournisseur, Set.of());
        fournisseurs.computeIfAbsent(locataire, cle -> new HashSet<>()).add(fournisseur);
    }

    @Override
    public boolean estFournisseur(LocataireId locataire, OrganisationPartenaireId organisation) {
        return fournisseurs.getOrDefault(locataire, Set.of()).contains(organisation.valeur());
    }

    @Override
    public boolean existe(LocataireId locataire, OrganisationPartenaireId organisation) {
        return sites.getOrDefault(locataire, Map.of()).containsKey(organisation.valeur());
    }

    @Override
    public Set<UUID> sitesDesservis(LocataireId locataire, OrganisationPartenaireId organisation) {
        return sites.getOrDefault(locataire, Map.of()).getOrDefault(organisation.valeur(), Set.of());
    }
}
