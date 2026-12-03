#!/usr/bin/env python3
"""Génère le changeset Liquibase de démonstration du gabarit de référentiels (VF-00b, CA-6).

Source unique : backend/src/main/resources/referentiel/gabarits/services-alimentaires.json. Les tenants de démonstration reçoivent
exactement ce qu'un tenant inscrit reçoit ; PariteDemoGabaritTest échoue si le SQL n'a pas été régénéré après une modification.
Identifiants déterministes : md5(tenant || 'gabarit' || code[/valeur]), que les autres changesets de démonstration peuvent citer.
"""
import json
import pathlib

RACINE = pathlib.Path(__file__).resolve().parent.parent
GABARIT = RACINE / "backend/src/main/resources/referentiel/gabarits/services-alimentaires.json"
SORTIE = RACINE / "backend/src/main/resources/db/changelog/referentiel/demo-gabarit.sql"
TENANTS = ["0f3c2b1a-0000-4000-8000-00000000d3a0", "0f3c2b1a-0000-4000-8000-00000000e2e9"]
PAS_ORDRE = 10


def sql(texte):
    return "'" + texte.replace("'", "''") + "'"


def libelles(dictionnaire):
    return sql(json.dumps(dictionnaire, ensure_ascii=False))


def changeset(gabarit, tenant, rang):
    catalogues = ",\n".join(
        f"       ({sql(c['code'])}, {libelles(c['libelles'])})" for c in gabarit["catalogues"])
    valeurs = ",\n".join(
        f"       ({sql(c['code'])}, {sql(v['code'])}, {libelles(v['libelles'])}, {(i + 1) * PAS_ORDRE})"
        for c in gabarit["catalogues"] for i, v in enumerate(c["valeurs"]))
    return f"""--changeset vinafood:referentiel:demo-gabarit-{rang} context:demo
-- Gabarit « {gabarit['code']} » v{gabarit['version']} pour le tenant fictif {tenant} (généré par scripts/generer_demo_gabarit.py).
SELECT set_config('app.locataire_id', '{tenant}', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT '{tenant}'::uuid, md5('{tenant}' || 'gabarit' || c.code)::uuid, c.code, c.libelles::jsonb
FROM (VALUES
{catalogues}) AS c(code, libelles);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '{tenant}'::uuid, md5('{tenant}' || 'gabarit' || v.catalogue || '/' || v.code)::uuid,
       md5('{tenant}' || 'gabarit' || v.catalogue)::uuid, v.code, v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES
{valeurs}) AS v(catalogue, code, libelles, ordre);
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id = '{tenant}';
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id = '{tenant}';
"""


def main():
    gabarit = json.loads(GABARIT.read_text(encoding="utf-8"))
    corps = "\n".join(changeset(gabarit, tenant, rang) for rang, tenant in enumerate(TENANTS, start=1))
    SORTIE.write_text("--liquibase formatted sql\n\n" + corps, encoding="utf-8")
    print(f"{SORTIE.relative_to(RACINE)} : {len(gabarit['catalogues'])} catalogues × {len(TENANTS)} tenants")


if __name__ == "__main__":
    main()
