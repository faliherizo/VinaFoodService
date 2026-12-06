"""
Essais du générateur du dictionnaire de données (ENF-07), sur un petit dépôt fictif construit dans un dossier temporaire.

    python3 -m unittest discover -s scripts/tests
"""
import contextlib
import io
import json
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

import generer_dictionnaire_donnees as generateur  # noqa: E402

SCHEMA_SQL = """\
--liquibase formatted sql

--changeset vinafood:tarification:001-listes
-- VF-03 (EF-09, ADR 0112) : listes de prix.
CREATE SCHEMA IF NOT EXISTS tarification;
CREATE TABLE tarification.liste_prix (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    etat         VARCHAR(10) NOT NULL DEFAULT 'APPLIQUEE',
    ancien       INTEGER,
    rang         BIGINT      GENERATED ALWAYS AS IDENTITY,
    CONSTRAINT liste_prix_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT liste_prix_etat_ck CHECK (etat IN ('APPLIQUEE', 'REJETEE'))
);
-- Une ligne par prix lu ; jamais supprimée.
CREATE TABLE tarification.ligne (
    locataire_id UUID    NOT NULL,
    liste_id     UUID    NOT NULL,
    numero       INTEGER NOT NULL CONSTRAINT ligne_numero_ck CHECK (numero > 0),
    CONSTRAINT ligne_pk PRIMARY KEY (locataire_id, liste_id, numero),
    CONSTRAINT ligne_liste_fk FOREIGN KEY (locataire_id, liste_id) REFERENCES tarification.liste_prix (locataire_id, id)
);
CREATE INDEX ligne_liste_ix ON tarification.ligne (locataire_id, liste_id);
ALTER TABLE tarification.liste_prix ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.liste_prix FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.liste_prix
    USING (locataire_id = current_setting('app.locataire_id')::uuid)
    WITH CHECK (locataire_id = current_setting('app.locataire_id')::uuid);
ALTER TABLE tarification.ligne ENABLE ROW LEVEL SECURITY;
GRANT SELECT, INSERT, UPDATE ON tarification.liste_prix, tarification.ligne TO ${role_application};
--rollback DROP TABLE tarification.ligne;

--changeset vinafood:tarification:002-evolution splitStatements:false
-- VF-03c (EF-09) : variation et état élargi.
ALTER TABLE tarification.liste_prix
    ADD COLUMN variation NUMERIC(9, 1),
    DROP COLUMN ancien;
ALTER TABLE tarification.liste_prix ALTER COLUMN variation TYPE NUMERIC(16, 1);
ALTER TABLE tarification.liste_prix DROP CONSTRAINT liste_prix_etat_ck;
ALTER TABLE tarification.liste_prix ADD CONSTRAINT liste_prix_etat_ck CHECK (etat IN ('APPLIQUEE', 'EN_EXAMEN'));
ALTER TABLE tarification.ligne RENAME TO ligne_liste_prix;
ALTER TABLE tarification.ligne_liste_prix RENAME CONSTRAINT ligne_pk TO ligne_liste_prix_pk;
REVOKE UPDATE ON tarification.ligne_liste_prix FROM ${role_application};
CREATE FUNCTION tarification.immuable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'ligne immuable; aucune modification';
END;
$$;
CREATE TRIGGER ligne_immuable BEFORE UPDATE OR DELETE ON tarification.ligne_liste_prix
    FOR EACH ROW EXECUTE FUNCTION tarification.immuable();

--changeset vinafood:tarification:003-demo context:demo
CREATE TABLE tarification.table_de_demo (id UUID);
INSERT INTO tarification.liste_prix (locataire_id, id, etat) VALUES ('a', 'b', 'APPLIQUEE; vraiment');
"""

FICHE_ECRAN = """\
# 05 — Prix et contrats

| | |
|---|---|
| Exigences | EF-09 |
| Stories | VF-03 (prix), VF-03c |
| Routes | `/approvisionnement/prix`, `/approvisionnement/prix/listes/:id` |
"""

CARNET = """\
| Story | Titre | Exigences | Modules | Dépend de | Lot | État |
|---|---|---|---|---|---|---|
| [VF-03](VF-03.md) | Prix | EF-09, EF-43 | `tarification`, `integration` | VF-02 | A | Fait |
| [VF-03c](VF-03c.md) | Sérialisation | EF-09-11 | `tarification` | VF-03 | A | Fait |
| VF-99 | Autre | EF-50 | `menu` | — | A | À faire |
"""

OPENAPI = {
    "openapi": "3.1.0",
    "paths": {
        "/api/v1/tarification/listes-prix": {
            "get": {"operationId": "listerListes", "tags": ["listes-prix-controller"]},
            "post": {"operationId": "chargerListe", "tags": ["listes-prix-controller"]},
        },
        "/api/v1/tarification/listes-prix/{id}/lignes": {
            "get": {"operationId": "lignesListe", "tags": ["listes-prix-controller"]},
        },
        "/api/v1/inconnu": {"get": {"operationId": "orpheline", "tags": ["inconnu-controller"]}},
    },
}


def ecrire(racine: Path, relatif: str, contenu: str) -> None:
    fichier = racine / relatif
    fichier.parent.mkdir(parents=True, exist_ok=True)
    fichier.write_text(textwrap.dedent(contenu), encoding="utf-8")


def construire_depot(racine: Path) -> None:
    changelog = "backend/src/main/resources/db/changelog"
    ecrire(racine, f"{changelog}/db.changelog-master.yaml",
           "databaseChangeLog:\n  - include:\n      file: tarification/tarification.changelog.yaml\n"
           "      relativeToChangelogFile: true\n")
    ecrire(racine, f"{changelog}/tarification/tarification.changelog.yaml",
           "databaseChangeLog:\n  - include:\n      file: schema.sql\n      relativeToChangelogFile: true\n")
    ecrire(racine, f"{changelog}/tarification/schema.sql", SCHEMA_SQL)
    ecrire(racine, "backend/src/main/java/ca/vinaitsolution/vinafoodservice/tarification/api/controller/"
                   "ListesPrixController.java", "class ListesPrixController {}\n")
    ecrire(racine, "docs/api/openapi.json", json.dumps(OPENAPI))
    ecrire(racine, "docs/stories/README.md", CARNET)
    ecrire(racine, "docs/maquettes/ecrans/05-prix-et-contrats.md", FICHE_ECRAN)
    ecrire(racine, "docs/maquettes/ecrans/09-menus.md", "# 09 — Menus\n\n| Stories | VF-99 |\n| Route | `/menus` |\n")
    ecrire(racine, "e2e/donnees/ecrans.json", json.dumps({"ecrans": [{"chemin": "/approvisionnement/prix?onglet=a"}]}))


class GenerationDuDictionnaireTest(unittest.TestCase):

    def setUp(self):
        self.dossier = tempfile.TemporaryDirectory()
        self.racine = Path(self.dossier.name)
        construire_depot(self.racine)

    def tearDown(self):
        self.dossier.cleanup()

    def schema(self):
        return generateur.lire_schema(self.racine / "backend/src/main/resources/db/changelog")

    def test_rejoue_les_changesets_de_structure_et_ignore_ceux_de_donnees(self):
        # Arrange, Act
        tables = self.schema().tables

        # Assert
        self.assertEqual(["tarification.ligne_liste_prix", "tarification.liste_prix"], sorted(tables))

    def test_applique_ajouts_retraits_et_changements_de_type_des_colonnes(self):
        # Arrange, Act
        liste = self.schema().tables["tarification.liste_prix"]

        # Assert
        self.assertEqual(["locataire_id", "id", "etat", "rang", "variation"], [c.nom for c in liste.colonnes])
        self.assertEqual("NUMERIC(16, 1)", liste.colonne("variation").type)
        self.assertEqual("'APPLIQUEE'", liste.colonne("etat").defaut)
        self.assertEqual("identité générée", liste.colonne("rang").defaut)
        self.assertTrue(liste.colonne("etat").obligatoire)
        self.assertFalse(liste.colonne("variation").obligatoire)

    def test_remplace_une_contrainte_retiree_puis_ajoutee(self):
        # Arrange, Act
        liste = self.schema().tables["tarification.liste_prix"]

        # Assert
        verifications = [c.definition for c in liste.contraintes if c.nom == "liste_prix_etat_ck"]
        self.assertEqual(["CHECK (etat IN ('APPLIQUEE', 'EN_EXAMEN'))"], verifications)

    def test_suit_le_renommage_d_une_table_et_de_ses_contraintes(self):
        # Arrange, Act
        ligne = self.schema().tables["tarification.ligne_liste_prix"]

        # Assert
        noms = {c.nom: c.nature for c in ligne.contraintes}
        self.assertEqual({"ligne_numero_ck": "vérification", "ligne_liste_prix_pk": "clé primaire",
                          "ligne_liste_fk": "clé étrangère"}, noms)
        self.assertEqual("Une ligne par prix lu ; jamais supprimée.", ligne.description)
        self.assertEqual(["`ligne_liste_ix` (locataire_id, liste_id)"], ligne.index)
        self.assertEqual(["`ligne_immuable` before update or delete"], ligne.declencheurs)

    def test_distingue_rls_forcee_et_rls_seulement_activee(self):
        # Arrange, Act
        tables = self.schema().tables

        # Assert
        liste, ligne = tables["tarification.liste_prix"], tables["tarification.ligne_liste_prix"]
        self.assertEqual((True, True), (liste.rls_active, liste.rls_forcee))
        self.assertEqual((True, False), (ligne.rls_active, ligne.rls_forcee))
        self.assertIn("écriture sous la même condition", liste.politiques[0])

    def test_tient_les_droits_accordes_puis_revoques_au_role_applicatif(self):
        # Arrange, Act
        tables = self.schema().tables

        # Assert
        self.assertEqual({"INSERT", "SELECT", "UPDATE"}, set().union(*tables["tarification.liste_prix"].droits.values()))
        self.assertEqual({"INSERT", "SELECT"}, set().union(*tables["tarification.ligne_liste_prix"].droits.values()))

    def test_retient_la_story_et_les_exigences_citees_par_le_changeset(self):
        # Arrange, Act
        liste = self.schema().tables["tarification.liste_prix"]

        # Assert
        self.assertEqual({"VF-03", "VF-03c", "EF-09", "ADR 0112"}, liste.references)

    def test_ne_coupe_pas_une_instruction_sur_un_point_virgule_cite(self):
        # Arrange
        corps = "INSERT INTO t VALUES ('a;b');\nDO $corps$ BEGIN PERFORM 1; END $corps$;\n-- fin\n"

        # Act
        instructions = generateur.decouper_instructions(corps)

        # Assert
        self.assertEqual(["INSERT INTO t VALUES ('a;b')", "DO $corps$ BEGIN PERFORM 1; END $corps$"],
                         [i for _, i in instructions])

    def test_developpe_les_plages_d_exigences_du_carnet(self):
        # Arrange, Act
        stories = generateur.lire_stories(self.racine / "docs/stories/README.md")

        # Assert
        self.assertEqual(({"EF-09", "EF-10", "EF-11"}, {"tarification"}), stories["VF-03c"])
        self.assertEqual(({"EF-09", "EF-43"}, {"tarification", "integration"}), stories["VF-03"])

    def test_page_du_module_relie_tables_api_ecrans_et_exigences(self):
        # Arrange, Act
        fichiers = generateur.generer(self.racine)

        # Assert
        page = fichiers["tarification.md"]
        self.assertIn("- EF-09 — VF-03, VF-03c", page)
        self.assertIn("- EF-43 — VF-03", page)
        self.assertNotIn("EF-50", page)
        self.assertIn("| [05 — Prix et contrats](../maquettes/ecrans/05-prix-et-contrats.md) | "
                      "`/approvisionnement/prix`, `/approvisionnement/prix/listes/:id` | oui |", page)
        self.assertNotIn("09 — Menus", page)
        self.assertIn("Opérations d'API qui la nomment : `GET /api/v1/tarification/listes-prix` ; "
                      "`POST /api/v1/tarification/listes-prix` ; `GET /api/v1/tarification/listes-prix/{id}/lignes`",
                      page)
        self.assertIn("| GET | `/api/v1/tarification/listes-prix/{id}/lignes` | `lignesListe` |", page)

    def test_index_compte_et_signale_les_tables_sans_rls_forcee_et_les_operations_orphelines(self):
        # Arrange, Act
        index = generateur.generer(self.racine)["README.md"]

        # Assert
        self.assertIn("**2 tables** dans 1 modules ; **4 opérations d'API** ; tables sans RLS forcée : 1 "
                      "(`tarification.ligne_liste_prix`).", index)
        self.assertIn("| [`tarification`](tarification.md) | 2 | 3 | 1 | 4 |", index)
        self.assertIn("Opérations sans module reconnu : `GET /api/v1/inconnu`", index)

    def test_verifier_echoue_tant_que_le_dictionnaire_n_est_pas_ecrit_puis_reussit(self):
        # Arrange
        arguments = ["--racine", str(self.racine)]
        sortie = io.StringIO()

        # Act
        with contextlib.redirect_stderr(sortie), contextlib.redirect_stdout(io.StringIO()):
            avant = generateur.main(arguments + ["--verifier"])
            ecriture = generateur.main(arguments)
            apres = generateur.main(arguments + ["--verifier"])

        # Assert
        self.assertEqual((1, 0, 0), (avant, ecriture, apres))
        self.assertIn("dictionnaire de données périmé : tarification.md", sortie.getvalue())

    def test_ecriture_retire_la_page_d_un_module_disparu(self):
        # Arrange
        perime = self.racine / "docs/dictionnaire-donnees/ancien.md"
        perime.parent.mkdir(parents=True)
        perime.write_text("périmé", encoding="utf-8")

        # Act
        with contextlib.redirect_stdout(io.StringIO()):
            generateur.main(["--racine", str(self.racine)])

        # Assert
        self.assertFalse(perime.exists())
        self.assertTrue((self.racine / "docs/dictionnaire-donnees/tarification.md").exists())


if __name__ == "__main__":
    unittest.main()
