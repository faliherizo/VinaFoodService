package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.EmetteurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Doublure du port des fournisseurs d'identité ; mêmes garanties que l'adaptateur (suite de contrat). */
public final class FournisseurIdentiteMemoire implements FournisseurIdentiteRepository {

    private final Map<LocataireId, Optional<FournisseurIdentite>> parTenant = new HashMap<>();

    public LocataireId inscrire() {
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        parTenant.put(tenant, Optional.empty());
        return tenant;
    }

    @Override
    public void enregistrer(FournisseurIdentite fournisseur) {
        if (!parTenant.containsKey(fournisseur.locataire())) {
            throw new LocataireIntrouvable();
        }
        if (parTenant.values().stream().flatMap(Optional::stream).anyMatch(autre -> !autre.locataire().equals(fournisseur.locataire())
                && autre.adresses().emetteur().equals(fournisseur.adresses().emetteur()))) {
            throw new EmetteurDejaUtilise();
        }
        parTenant.put(fournisseur.locataire(), Optional.of(fournisseur));
    }

    @Override
    public Optional<FournisseurIdentite> charger(LocataireId locataire) {
        return parTenant.getOrDefault(locataire, Optional.empty());
    }
}
