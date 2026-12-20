package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Profils OData en mémoire (VF-47), au même contrat que PostgreSQL : un par tenant, remplacé sur la version lue. */
public class ProfilsODataMemoire implements ProfilODataRepository {

    private final Map<LocataireId, ProfilOData> profils = new HashMap<>();

    @Override
    public Optional<ProfilOData> charger(LocataireId locataire) {
        return Optional.ofNullable(profils.get(locataire));
    }

    @Override
    public void enregistrer(ProfilOData profil, VersionAgregat versionLue) {
        Optional<ProfilOData> courant = charger(profil.locataire());
        long version = courant.map(lu -> lu.revision().version().numero()).orElse(0L);
        if (version != versionLue.numero()) {
            throw courant.map(lu -> lu.revision().concurrente()).orElseGet(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
        }
        profils.put(profil.locataire(), profil);
    }
}
