#!/usr/bin/env python3
"""
Dictionnaire de données de VinaFoodService (ENF-07), généré — jamais écrit à la main.

    python3 scripts/generer_dictionnaire_donnees.py             # écrit docs/dictionnaire-donnees/
    python3 scripts/generer_dictionnaire_donnees.py --verifier  # échoue si le dictionnaire versionné n'est plus à jour

Sources, toutes versionnées dans le dépôt :
- le schéma : changelogs Liquibase `backend/src/main/resources/db/changelog/**` rejoués dans l'ordre du changelog maître
  (tables, colonnes, clés, contraintes, index, déclencheurs, RLS, droits du rôle applicatif). Les changesets de données
  (contextes `demo`, `volume`, `test`) sont ignorés : ils ne changent pas la structure ;
- le contrat d'API : `docs/api/openapi.json`, chaque opération rattachée à son module par la classe de son contrôleur ;
- les écrans : fiches `docs/maquettes/ecrans/*.md` (stories, route) et `e2e/donnees/ecrans.json` (écrans contrôlés) ;
- les exigences : carnet `docs/stories/README.md` (exigences EF et modules de chaque story).

Bibliothèque standard seulement. Sortie déterministe (aucun horodatage) : `--verifier` sert de porte en CI.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

RACINE_DEPOT = Path(__file__).resolve().parent.parent
CONTEXTES_DE_DONNEES = {"demo", "volume", "test"}
METHODES_HTTP = ("get", "post", "put", "patch", "delete")
MOTS_FIN_DE_TYPE = {"NOT", "NULL", "DEFAULT", "CONSTRAINT", "PRIMARY", "REFERENCES", "CHECK", "UNIQUE", "GENERATED",
                    "COLLATE"}


# ---------------------------------------------------------------------------------------------------------------- modèle
@dataclass
class Colonne:
    nom: str
    type: str
    obligatoire: bool = False
    defaut: str = ""


@dataclass
class Contrainte:
    nom: str
    nature: str
    definition: str


@dataclass
class Table:
    module: str
    nom: str
    origine: str
    description: str = ""
    colonnes: list[Colonne] = field(default_factory=list)
    contraintes: list[Contrainte] = field(default_factory=list)
    index: list[str] = field(default_factory=list)
    declencheurs: list[str] = field(default_factory=list)
    politiques: list[str] = field(default_factory=list)
    rls_active: bool = False
    rls_forcee: bool = False
    droits: dict[str, set[str]] = field(default_factory=dict)
    references: set[str] = field(default_factory=set)

    def colonne(self, nom: str) -> Colonne | None:
        return next((c for c in self.colonnes if c.nom == nom), None)


@dataclass
class Changeset:
    identifiant: str
    contextes: set[str]
    description: str
    corps: str


@dataclass
class Operation:
    methode: str
    chemin: str
    identifiant: str
    module: str


@dataclass
class Ecran:
    fiche: str
    titre: str
    stories: set[str]
    routes: list[str]
    controle_e2e: bool


# ------------------------------------------------------------------------------------------------------- lecture du SQL
def lire_inclusions(fichier: Path) -> list[Path]:
    """Fichiers inclus par un changelog YAML, dans l'ordre (`file:` relatif au changelog)."""
    texte = fichier.read_text(encoding="utf-8")
    return [fichier.parent / nom for nom in re.findall(r"^\s*file:\s*(\S+)\s*$", texte, re.MULTILINE)]


def fichiers_sql_par_module(dossier_changelog: Path) -> list[tuple[str, Path]]:
    resultat = []
    for changelog_module in lire_inclusions(dossier_changelog / "db.changelog-master.yaml"):
        module = changelog_module.parent.name
        resultat.extend((module, sql) for sql in lire_inclusions(changelog_module) if sql.suffix == ".sql")
    return resultat


def decouper_changesets(texte: str) -> list[Changeset]:
    changesets: list[Changeset] = []
    for bloc in re.split(r"^(?=--changeset )", texte, flags=re.MULTILINE)[1:]:
        entete, _, reste = bloc.partition("\n")
        identifiant = entete.split()[1]
        contexte = re.search(r"context:(\S+)", entete)
        contextes = set(re.findall(r"[a-z]+", contexte.group(1))) - {"and", "or", "not"} if contexte else set()
        description = []
        for ligne in reste.splitlines():
            if not ligne.startswith("--") or ligne.startswith("--rollback"):
                break
            description.append(ligne[2:].strip())
        changesets.append(Changeset(identifiant, contextes, " ".join(description), reste))
    return changesets


def est_de_donnees(changeset: Changeset) -> bool:
    return bool(changeset.contextes) and changeset.contextes <= CONTEXTES_DE_DONNEES


def decouper_instructions(corps: str) -> list[tuple[str, str]]:
    """(commentaires qui précèdent, instruction) ; respecte les chaînes '…' et les blocs $balise$…$balise$."""
    instructions, commentaires, courant = [], [], []
    i, n = 0, len(corps)
    while i < n:
        if corps.startswith("--", i):
            fin = corps.find("\n", i)
            fin = n if fin < 0 else fin
            if not "".join(courant).strip() and not corps.startswith("--rollback", i):
                commentaires.append(corps[i + 2:fin].strip())
            i = fin
            continue
        dollar = re.match(r"\$[A-Za-z_]*\$", corps[i:])
        if dollar or corps[i] == "'":
            fermeture = dollar.group(0) if dollar else "'"
            fin = corps.find(fermeture, i + len(fermeture))
            fin = n if fin < 0 else fin + len(fermeture)
            courant.append(corps[i:fin])
            i = fin
            continue
        if corps[i] == ";":
            instruction = " ".join("".join(courant).split())
            if instruction:
                instructions.append((" ".join(c for c in commentaires if c), instruction))
            commentaires, courant = [], []
        else:
            courant.append(corps[i])
        i += 1
    return instructions


def separer_premier_niveau(texte: str, separateur: str = ",") -> list[str]:
    morceaux, profondeur, courant, dans_chaine = [], 0, [], False
    for car in texte:
        if car == "'":
            dans_chaine = not dans_chaine
        elif not dans_chaine and car == "(":
            profondeur += 1
        elif not dans_chaine and car == ")":
            profondeur -= 1
        if car == separateur and profondeur == 0 and not dans_chaine:
            morceaux.append("".join(courant).strip())
            courant = []
        else:
            courant.append(car)
    if "".join(courant).strip():
        morceaux.append("".join(courant).strip())
    return morceaux


def entre_parentheses(texte: str) -> tuple[str, str]:
    """Contenu des premières parenthèses équilibrées, et ce qui suit."""
    debut = texte.index("(")
    profondeur = 0
    for position in range(debut, len(texte)):
        profondeur += {"(": 1, ")": -1}.get(texte[position], 0)
        if profondeur == 0:
            return texte[debut + 1:position], texte[position + 1:]
    return texte[debut + 1:], ""


# ----------------------------------------------------------------------------------------------- application au schéma
class Schema:
    """Le schéma obtenu en rejouant, dans l'ordre, les instructions de structure des changelogs."""

    def __init__(self) -> None:
        self.tables: dict[str, Table] = {}

    def appliquer(self, module: str, changeset: Changeset, commentaire: str, instruction: str) -> None:
        majuscules = instruction.upper()
        for prefixe, traitement in (
                ("CREATE TABLE", self._creer_table), ("ALTER TABLE", self._modifier_table),
                ("DROP TABLE", self._supprimer_table), ("CREATE INDEX", self._creer_index),
                ("CREATE UNIQUE INDEX", self._creer_index), ("CREATE POLICY", self._creer_politique),
                ("CREATE TRIGGER", self._creer_declencheur), ("GRANT", self._accorder), ("REVOKE", self._revoquer)):
            if majuscules.startswith(prefixe):
                traitement(module, changeset, commentaire, instruction)
                return

    def _table(self, nom: str) -> Table | None:
        return self.tables.get(nom.lower().replace('"', ""))

    def _creer_table(self, module: str, changeset: Changeset, commentaire: str, instruction: str) -> None:
        nom = re.match(r"CREATE TABLE (?:IF NOT EXISTS )?(\S+?)\s*\(", instruction, re.IGNORECASE).group(1).lower()
        propre = commentaire.removeprefix(changeset.description).strip()
        table = Table(module, nom, changeset.identifiant, propre,
                      references=references_de(changeset.description + " " + commentaire))
        contenu, _ = entre_parentheses(instruction)
        for element in separer_premier_niveau(contenu):
            ajouter_element(table, element)
        self.tables[nom] = table

    def _supprimer_table(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        for nom in re.sub(r"(?i)^DROP TABLE (IF EXISTS )?|\s+CASCADE$", "", instruction).split(","):
            self.tables.pop(nom.strip().lower(), None)

    def _modifier_table(self, _m: str, changeset: Changeset, commentaire: str, instruction: str) -> None:
        trouve = re.match(r"ALTER TABLE (?:IF EXISTS )?(?:ONLY )?(\S+)\s+(.*)$", instruction, re.IGNORECASE)
        table = self._table(trouve.group(1))
        if table is None:
            return
        actions = trouve.group(2)
        renommage = re.match(r"RENAME TO (\S+)$", actions, re.IGNORECASE)
        if renommage:
            del self.tables[table.nom]
            table.nom = f"{table.nom.split('.')[0]}.{renommage.group(1).lower()}"
            self.tables[table.nom] = table
            return
        table.references |= references_de(changeset.description + " " + commentaire)
        for action in separer_premier_niveau(actions):
            modifier(table, action)

    def _creer_index(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        trouve = re.match(r"CREATE (UNIQUE )?INDEX (?:IF NOT EXISTS )?(\S+) ON (\S+)\s*(.*)$", instruction,
                          re.IGNORECASE)
        table = self._table(trouve.group(3))
        if table is not None:
            unique = "unique " if trouve.group(1) else ""
            table.index.append(f"`{trouve.group(2)}` {unique}{trouve.group(4)}")

    def _creer_politique(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        trouve = re.match(r"CREATE POLICY (\S+) ON (\S+)\s*(.*)$", instruction, re.IGNORECASE)
        table = self._table(trouve.group(2))
        if table is not None:
            table.politiques.append(resumer_politique(trouve.group(1), trouve.group(3)))

    def _creer_declencheur(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        trouve = re.match(r"CREATE TRIGGER (\S+) (.*?) ON (\S+)", instruction, re.IGNORECASE)
        table = self._table(trouve.group(3))
        if table is not None:
            table.declencheurs.append(f"`{trouve.group(1)}` {trouve.group(2).lower()}")

    def _accorder(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        trouve = re.match(r"GRANT (.+?) ON (?:TABLE )?(\S.*?) TO ", instruction, re.IGNORECASE)
        if trouve is None or re.match(r"(SCHEMA|FUNCTION|SEQUENCE|ALL) ", trouve.group(2), re.IGNORECASE):
            return
        for nom in trouve.group(2).split(","):
            table = self._table(nom.strip())
            if table is not None:
                for droit in separer_premier_niveau(trouve.group(1)):
                    table.droits.setdefault(droit.split("(")[0].strip().upper(), set()).add(droit.strip())

    def _revoquer(self, _m: str, _c: Changeset, _k: str, instruction: str) -> None:
        trouve = re.match(r"REVOKE (.+?) ON (?:TABLE )?(\S.*?) FROM ", instruction, re.IGNORECASE)
        if trouve is None:
            return
        for nom in trouve.group(2).split(","):
            table = self._table(nom.strip())
            for droit in separer_premier_niveau(trouve.group(1)) if table else []:
                table.droits.get(droit.split("(")[0].strip().upper(), set()).discard(droit.strip())


def resumer_politique(nom: str, clauses: str) -> str:
    """`isolation_locataire` : lecture `(…)`, écriture identique — la condition d'écriture n'est répétée que si elle diffère."""
    lecture = re.search(r"USING (\(.*?\))(?= WITH CHECK|$)", clauses, re.IGNORECASE)
    ecriture = re.search(r"WITH CHECK (\(.*\))$", clauses, re.IGNORECASE)
    texte_lecture = lecture.group(1) if lecture else ""
    texte_ecriture = ecriture.group(1) if ecriture else ""
    resume = f"`{nom}` : lecture `{texte_lecture or 'sans condition'}`"
    if texte_ecriture == texte_lecture:
        return resume + ", écriture sous la même condition"
    return resume + (f", écriture `{texte_ecriture}`" if texte_ecriture else ", écriture sans condition propre")


def references_de(texte: str) -> set[str]:
    return set(re.findall(r"\b(?:VF-\d+[a-z]?|EF-\d+|ENF-\d+|ADR \d{4})\b", texte))


def ajouter_element(table: Table, element: str) -> None:
    trouve = re.match(r"CONSTRAINT (\S+)\s+(.*)$", element, re.IGNORECASE | re.DOTALL)
    if trouve:
        table.contraintes.append(Contrainte(trouve.group(1), nature_de(trouve.group(2)), trouve.group(2)))
    elif re.match(r"(PRIMARY KEY|UNIQUE|FOREIGN KEY|CHECK|EXCLUDE)\b", element, re.IGNORECASE):
        table.contraintes.append(Contrainte("", nature_de(element), element))
    else:
        ajouter_colonne(table, element)


def nature_de(definition: str) -> str:
    for motif, nature in (("PRIMARY KEY", "clé primaire"), ("FOREIGN KEY", "clé étrangère"), ("UNIQUE", "unicité"),
                          ("CHECK", "vérification"), ("EXCLUDE", "exclusion")):
        if definition.upper().startswith(motif):
            return nature
    return "autre"


def ajouter_colonne(table: Table, definition: str) -> None:
    jetons = definition.split()
    nom, reste = jetons[0].lower().replace('"', ""), jetons[1:]
    fin_type = next((i for i, j in enumerate(reste) if j.upper() in MOTS_FIN_DE_TYPE), len(reste))
    suite = " ".join(reste[fin_type:])
    colonne = Colonne(nom, " ".join(reste[:fin_type]), bool(re.search(r"NOT NULL|PRIMARY KEY", suite, re.IGNORECASE)))
    defaut = re.search(r"DEFAULT (.+?)(?= NOT NULL| NULL| CONSTRAINT| CHECK| REFERENCES| PRIMARY| UNIQUE|$)", suite,
                       re.IGNORECASE)
    colonne.defaut = defaut.group(1) if defaut else ""
    if re.search(r"GENERATED ALWAYS AS IDENTITY", suite, re.IGNORECASE):
        colonne.defaut = "identité générée"
    table.colonnes.append(colonne)
    for contrainte in re.finditer(r"(?:CONSTRAINT (\S+) )?(CHECK \(.*\)|REFERENCES \S+(?: \([^)]*\))?|UNIQUE|"
                                  r"PRIMARY KEY)", suite, re.IGNORECASE):
        definition_contrainte = contrainte.group(2)
        if definition_contrainte.upper().startswith("REFERENCES"):
            definition_contrainte = f"FOREIGN KEY ({nom}) {definition_contrainte}"
        elif not definition_contrainte.upper().startswith("CHECK"):
            definition_contrainte = f"{definition_contrainte} ({nom})"
        table.contraintes.append(Contrainte(contrainte.group(1) or "", nature_de(definition_contrainte),
                                            definition_contrainte))


def modifier(table: Table, action: str) -> None:
    majuscules = action.upper()
    if majuscules.startswith("ADD COLUMN"):
        ajouter_colonne(table, re.sub(r"(?i)^ADD COLUMN (IF NOT EXISTS )?", "", action))
    elif majuscules.startswith("ADD "):
        ajouter_element(table, action[4:].strip())
    elif majuscules.startswith("DROP COLUMN"):
        nom = re.sub(r"(?i)^DROP COLUMN (IF EXISTS )?", "", action).split()[0].lower()
        table.colonnes = [c for c in table.colonnes if c.nom != nom]
        table.contraintes = [c for c in table.contraintes if not re.search(rf"\b{nom}\b", c.definition)]
    elif majuscules.startswith("DROP CONSTRAINT"):
        nom = re.sub(r"(?i)^DROP CONSTRAINT (IF EXISTS )?", "", action).split()[0]
        table.contraintes = [c for c in table.contraintes if c.nom != nom]
    elif majuscules.startswith("RENAME CONSTRAINT"):
        ancien, nouveau = re.match(r"(?i)RENAME CONSTRAINT (\S+) TO (\S+)", action).groups()
        for contrainte in table.contraintes:
            contrainte.nom = nouveau if contrainte.nom == ancien else contrainte.nom
    elif majuscules.startswith("RENAME COLUMN"):
        ancien, nouveau = re.match(r"(?i)RENAME COLUMN (\S+) TO (\S+)", action).groups()
        if table.colonne(ancien.lower()):
            table.colonne(ancien.lower()).nom = nouveau.lower()
    elif majuscules.startswith("ALTER COLUMN"):
        modifier_colonne(table, action)
    else:
        modifier_rls(table, majuscules)


def modifier_colonne(table: Table, action: str) -> None:
    trouve = re.match(r"(?i)ALTER COLUMN (\S+) (.*)$", action)
    colonne = table.colonne(trouve.group(1).lower())
    if colonne is None:
        return
    changement = trouve.group(2)
    majuscules = changement.upper()
    if majuscules.startswith(("TYPE ", "SET DATA TYPE ")):
        colonne.type = re.sub(r"(?i)^(SET DATA )?TYPE ", "", changement).split(" USING ")[0]
    elif majuscules == "SET NOT NULL":
        colonne.obligatoire = True
    elif majuscules == "DROP NOT NULL":
        colonne.obligatoire = False
    elif majuscules.startswith("SET DEFAULT "):
        colonne.defaut = changement[12:]
    elif majuscules == "DROP DEFAULT":
        colonne.defaut = ""


def modifier_rls(table: Table, majuscules: str) -> None:
    etats = {"ENABLE ROW LEVEL SECURITY": ("rls_active", True), "DISABLE ROW LEVEL SECURITY": ("rls_active", False),
             "FORCE ROW LEVEL SECURITY": ("rls_forcee", True), "NO FORCE ROW LEVEL SECURITY": ("rls_forcee", False)}
    if majuscules in etats:
        attribut, valeur = etats[majuscules]
        setattr(table, attribut, valeur)


def lire_schema(dossier_changelog: Path) -> Schema:
    schema = Schema()
    for module, fichier in fichiers_sql_par_module(dossier_changelog):
        for changeset in decouper_changesets(fichier.read_text(encoding="utf-8")):
            if est_de_donnees(changeset):
                continue
            for commentaire, instruction in decouper_instructions(changeset.corps):
                schema.appliquer(module, changeset, commentaire, instruction)
    return schema


# ---------------------------------------------------------------------------------- API, stories, écrans (rattachements)
def kebab(nom: str) -> str:
    return re.sub(r"(?<!^)(?=[A-Z])", "-", nom).lower()


def modules_des_controleurs(dossier_java: Path) -> dict[str, str]:
    """Étiquette OpenAPI (`listes-prix-controller`) → module (`tarification`), d'après le paquet de la classe."""
    correspondances = {}
    for fichier in sorted(dossier_java.rglob("*Controller.java")):
        module = fichier.relative_to(dossier_java).parts[0]
        correspondances[kebab(fichier.stem)] = module
    return correspondances


def lire_operations(openapi: Path, controleurs: dict[str, str]) -> list[Operation]:
    contrat = json.loads(openapi.read_text(encoding="utf-8"))
    operations = []
    for chemin, methodes in contrat.get("paths", {}).items():
        for methode in METHODES_HTTP:
            if methode in methodes:
                detail = methodes[methode]
                etiquette = (detail.get("tags") or [""])[0]
                operations.append(Operation(methode.upper(), chemin, detail.get("operationId", ""),
                                            controleurs.get(etiquette, "")))
    return sorted(operations, key=lambda o: (o.module, o.chemin, o.methode))


def plages(texte: str, prefixe: str) -> set[str]:
    """« EF-01, 03-06 » → {EF-01, EF-03, …, EF-06} ; un nombre nu hérite du dernier préfixe vu."""
    trouves, courant = set(), None
    for nom, debut, fin in re.findall(r"(?:([A-Z]+)-)?(\d+)(?:-(\d+))?", texte):
        courant = nom or courant
        if courant == prefixe:
            trouves.update(f"{prefixe}-{n:02d}" for n in range(int(debut), int(fin or debut) + 1))
    return trouves


def lire_stories(carnet: Path) -> dict[str, tuple[set[str], set[str]]]:
    """Story → (exigences EF, modules), d'après le carnet."""
    stories = {}
    for ligne in carnet.read_text(encoding="utf-8").splitlines():
        cellules = [c.strip() for c in ligne.strip().strip("|").split("|")]
        identifiant = re.match(r"\[?(VF-\d+[a-z]?)\]?", cellules[0]) if cellules else None
        if identifiant and len(cellules) >= 4:
            stories[identifiant.group(1)] = (plages(cellules[2], "EF"), set(re.findall(r"`([a-z]+)`", cellules[3])))
    return stories


def champ_de_fiche(texte: str, *libelles: str) -> str:
    for libelle in libelles:
        trouve = re.search(rf"^\| {libelle} \| (.*) \|$", texte, re.MULTILINE)
        if trouve:
            return trouve.group(1)
    return ""


def lire_ecrans(dossier_fiches: Path, ecrans_e2e: Path) -> list[Ecran]:
    chemins_e2e = [e["chemin"].split("?")[0] for e in json.loads(ecrans_e2e.read_text(encoding="utf-8"))["ecrans"]]
    ecrans = []
    for fiche in sorted(dossier_fiches.glob("*.md")):
        texte = fiche.read_text(encoding="utf-8")
        titre = re.search(r"^# (.*)$", texte, re.MULTILINE)
        routes = re.findall(r"`(/[^`]*)`", champ_de_fiche(texte, "Routes", "Route"))
        stories = set(re.findall(r"VF-\d+[a-z]?", champ_de_fiche(texte, "Stories")))
        motifs = [re.compile("^" + re.sub(r":[A-Za-z]+", "[^/]+", r) + "$") for r in routes]
        controle = any(m.match(c) for m in motifs for c in chemins_e2e)
        ecrans.append(Ecran(fiche.name, titre.group(1) if titre else fiche.stem, stories, routes, controle))
    return ecrans


def singulier(mot: str) -> str:
    return mot[:-1] if len(mot) > 3 and mot[-1] in "sx" else mot


def operations_probables(table: Table, operations: list[Operation]) -> list[Operation]:
    """Opérations du module dont un segment de chemin nomme la table (au singulier ou au pluriel)."""
    mots = [singulier(m) for m in table.nom.split(".")[1].split("_")]
    retenues = []
    for operation in operations:
        segments = [s for s in operation.chemin.split("/") if s and not s.startswith("{")]
        if any([singulier(m) for m in s.split("-")] == mots for s in segments):
            retenues.append(operation)
    return retenues


# ------------------------------------------------------------------------------------------------------------- rendu
def cellule(texte: str) -> str:
    return texte.replace("|", "\\|").replace("\n", " ")


@dataclass
class Rattachements:
    operations: list[Operation]
    stories: dict[str, tuple[set[str], set[str]]]
    ecrans: list[Ecran]

    def stories_du_module(self, module: str) -> list[str]:
        return sorted((s for s, (_, modules) in self.stories.items() if module in modules), key=cle_story)

    def exigences_du_module(self, module: str) -> dict[str, list[str]]:
        exigences: dict[str, list[str]] = {}
        for story in self.stories_du_module(module):
            for exigence in self.stories[story][0]:
                exigences.setdefault(exigence, []).append(story)
        return dict(sorted(exigences.items()))

    def ecrans_du_module(self, module: str) -> list[Ecran]:
        stories = set(self.stories_du_module(module))
        return [e for e in self.ecrans if e.stories & stories]

    def operations_du_module(self, module: str) -> list[Operation]:
        return [o for o in self.operations if o.module == module]


def cle_story(story: str) -> tuple[int, str]:
    trouve = re.match(r"VF-(\d+)([a-z]?)", story)
    return int(trouve.group(1)), trouve.group(2)


def rendre_table(table: Table, operations: list[Operation]) -> list[str]:
    lignes = [f"### `{table.nom}`", ""]
    if table.description:
        lignes += [table.description, ""]
    rls = "activée et **forcée**" if table.rls_active and table.rls_forcee else (
        "activée (non forcée)" if table.rls_active else "**aucune**")
    lignes += [f"- Créée par le changeset `{table.origine}`"
               + (f" — {', '.join(sorted(table.references))}" if table.references else ""),
               f"- Sécurité au niveau des lignes : {rls}"]
    lignes += [f"  - politique {cellule(p)}" for p in table.politiques]
    droits = sorted(d for ensemble in table.droits.values() for d in ensemble)
    lignes.append(f"- Droits du rôle applicatif : {', '.join(droits) if droits else 'aucun'}")
    lignes += [f"- Déclencheur {d}" for d in table.declencheurs]
    lignes += ["", "| Colonne | Type | Obligatoire | Défaut |", "|---|---|---|---|"]
    lignes += [f"| `{c.nom}` | {cellule(c.type)} | {'oui' if c.obligatoire else 'non'} | {cellule(c.defaut)} |"
               for c in table.colonnes]
    if table.contraintes:
        lignes += ["", "| Contrainte | Nature | Définition |", "|---|---|---|"]
        lignes += [f"| `{c.nom or '—'}` | {c.nature} | `{cellule(c.definition)}` |" for c in table.contraintes]
    if table.index:
        lignes += ["", "Index : " + " ; ".join(cellule(i) for i in table.index)]
    if operations:
        lignes += ["", "Opérations d'API qui la nomment : "
                   + " ; ".join(f"`{o.methode} {o.chemin}`" for o in operations)]
    return lignes + [""]


def rendre_module(module: str, tables: list[Table], liens: Rattachements) -> str:
    operations = liens.operations_du_module(module)
    lignes = [f"# Module `{module}`", "",
              "> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.", "",
              f"{len(tables)} table(s), {len(operations)} opération(s) d'API.", "", "## Exigences servies", ""]
    exigences = liens.exigences_du_module(module)
    lignes += [f"- {e} — {', '.join(s)}" for e, s in exigences.items()] or ["Aucune exigence EF rattachée au carnet."]
    lignes += ["", "## Écrans", ""]
    ecrans = liens.ecrans_du_module(module)
    if ecrans:
        lignes += ["| Fiche | Routes | Contrôlé en e2e |", "|---|---|---|"]
        lignes += [f"| [{cellule(e.titre)}](../maquettes/ecrans/{e.fiche}) | "
                   f"{', '.join(f'`{r}`' for r in e.routes) or '—'} | {'oui' if e.controle_e2e else 'non'} |"
                   for e in ecrans]
    else:
        lignes.append("Aucun écran rattaché (module sans interface propre ou socle).")
    lignes += ["", "## Tables", ""]
    for table in tables:
        lignes += rendre_table(table, operations_probables(table, operations))
    lignes += ["## Opérations d'API du module", ""]
    if operations:
        lignes += ["| Méthode | Chemin | Opération |", "|---|---|---|"]
        lignes += [f"| {o.methode} | `{o.chemin}` | `{o.identifiant}` |" for o in operations]
    else:
        lignes.append("Aucune.")
    return "\n".join(lignes) + "\n"


def rendre_index(modules: dict[str, list[Table]], liens: Rattachements) -> str:
    tables = [t for liste in modules.values() for t in liste]
    sans_rls = [t.nom for t in tables if not (t.rls_active and t.rls_forcee)]
    lignes = ["# Dictionnaire de données", "",
              "> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main. Régénérer :",
              "> `python3 scripts/generer_dictionnaire_donnees.py` ; vérifier qu'il est à jour : `… --verifier`.", "",
              "Sources : changelogs Liquibase (`backend/src/main/resources/db/changelog/`, changesets de structure "
              "seulement), contrat d'API (`docs/api/openapi.json`), fiches d'écrans (`docs/maquettes/ecrans/`), écrans "
              "contrôlés en e2e (`e2e/donnees/ecrans.json`) et carnet des stories (`docs/stories/README.md`).", "",
              "Chaque table est rattachée à son module (le dossier de son changelog), à la story et aux exigences citées "
              "par le changeset qui la crée, aux opérations d'API de son module dont un chemin la nomme, et aux écrans "
              "des stories du module. Ce rattachement par les noms est indicatif : le contrat d'API fait foi.", "",
              f"**{len(tables)} tables** dans {len(modules)} modules ; **{len(liens.operations)} opérations d'API** ; "
              f"tables sans RLS forcée : {len(sans_rls)}"
              + (f" ({', '.join(f'`{n}`' for n in sans_rls)})" if sans_rls else "") + ".", "",
              "| Module | Tables | Opérations d'API | Écrans | Exigences EF |", "|---|---|---|---|---|"]
    for module, liste in modules.items():
        lignes.append(f"| [`{module}`]({module}.md) | {len(liste)} | {len(liens.operations_du_module(module))} | "
                      f"{len(liens.ecrans_du_module(module))} | {len(liens.exigences_du_module(module))} |")
    orphelines = [o for o in liens.operations if not o.module]
    if orphelines:
        lignes += ["", "Opérations sans module reconnu : " + ", ".join(f"`{o.methode} {o.chemin}`" for o in orphelines)]
    return "\n".join(lignes) + "\n"


def generer(racine: Path) -> dict[str, str]:
    """Nom de fichier → contenu, pour tout le dossier `docs/dictionnaire-donnees/`."""
    schema = lire_schema(racine / "backend/src/main/resources/db/changelog")
    controleurs = modules_des_controleurs(racine / "backend/src/main/java/ca/vinaitsolution/vinafoodservice")
    liens = Rattachements(lire_operations(racine / "docs/api/openapi.json", controleurs),
                          lire_stories(racine / "docs/stories/README.md"),
                          lire_ecrans(racine / "docs/maquettes/ecrans", racine / "e2e/donnees/ecrans.json"))
    modules: dict[str, list[Table]] = {}
    for table in sorted(schema.tables.values(), key=lambda t: (t.module, t.nom)):
        modules.setdefault(table.module, []).append(table)
    fichiers = {"README.md": rendre_index(modules, liens)}
    fichiers.update({f"{module}.md": rendre_module(module, tables, liens) for module, tables in modules.items()})
    return fichiers


def main(arguments: list[str] | None = None) -> int:
    analyseur = argparse.ArgumentParser(description=__doc__.splitlines()[1])
    analyseur.add_argument("--racine", type=Path, default=RACINE_DEPOT, help="racine du dépôt")
    analyseur.add_argument("--sortie", type=Path, help="dossier de sortie (défaut : <racine>/docs/dictionnaire-donnees)")
    analyseur.add_argument("--verifier", action="store_true", help="échoue si le dictionnaire versionné diffère")
    options = analyseur.parse_args(arguments)
    sortie = options.sortie or options.racine / "docs" / "dictionnaire-donnees"
    fichiers = generer(options.racine)
    if options.verifier:
        existants = {f.name: f.read_text(encoding="utf-8") for f in sortie.glob("*.md")} if sortie.exists() else {}
        ecarts = sorted(set(fichiers) ^ set(existants) | {n for n in fichiers if existants.get(n) != fichiers[n]})
        for nom in ecarts:
            print(f"dictionnaire de données périmé : {nom}", file=sys.stderr)
        return 1 if ecarts else 0
    sortie.mkdir(parents=True, exist_ok=True)
    for ancien in sortie.glob("*.md"):
        if ancien.name not in fichiers:
            ancien.unlink()
    for nom, contenu in fichiers.items():
        (sortie / nom).write_text(contenu, encoding="utf-8")
    print(f"{len(fichiers) - 1} modules écrits dans {sortie}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
