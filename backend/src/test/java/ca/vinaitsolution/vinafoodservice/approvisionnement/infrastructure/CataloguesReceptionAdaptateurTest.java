package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CataloguesReceptionContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat des catalogues offerts au constat contre les ports publiés d'organisation et de catalogue sur PostgreSQL réel (VF-91). */
class CataloguesReceptionAdaptateurTest extends IntegrationPostgres implements CataloguesReceptionContrat {

    @Autowired
    private LieuxApprovisionnement lieux;

    @Autowired
    private DenreesSubstituables denrees;

    private CoutJeuEssai jeu;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
    }

    @Override
    public LieuxApprovisionnement lieux() {
        return lieux;
    }

    @Override
    public DenreesSubstituables denrees() {
        return denrees;
    }

    @Override
    public LocataireId locataire() {
        return new LocataireId(jeu.locataire);
    }

    @Override
    public SiteId site() {
        return new SiteId(jeu.site);
    }

    @Override
    public SiteId autreSite() {
        return new SiteId(jeu.autreSite);
    }

    @Override
    public UUID ranger(SiteId site, String code, String nom) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.lieu_stockage (locataire_id, id, installation_id, code, nom) VALUES (:t, :id, :s, "
                + ":code, :nom)").param("t", jeu.locataire).param("id", id).param("s", site.valeur()).param("code", code).param("nom", nom)
                .update();
        return id;
    }

    @Override
    public UUID repertorier(String code, String nom, UUID unite, boolean estActive) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, est_active, modifie_par)
                VALUES (:t, :id, :code, :nom, :t, :u, :active, 'essai')
                """).param("t", jeu.locataire).param("id", id).param("code", code).param("nom", nom).param("u", unite)
                .param("active", estActive).update();
        return id;
    }
}
