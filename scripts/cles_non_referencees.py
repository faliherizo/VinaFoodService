#!/usr/bin/env python3
"""
Clés de traduction (client) et de messages (serveur) qu'aucun code de production ne référence.

    python3 scripts/cles_non_referencees.py                         # toutes les clés non référencées
    python3 scripts/cles_non_referencees.py --motif 'hl7|patient'   # seulement celles dont la clé ou le texte correspond

Sert d'inventaire avant un retrait (VF-54) : le résultat est une liste de **candidats**, à relire avant de retirer quoi que
ce soit. L'analyse est prudente — une clé est réputée vivante dès qu'un indice la rattache au code de production de son côté
(client : frontend/src hors essais ; serveur : backend/src/main/java) :

- son nom complet figure dans une chaîne littérale (essais exclus : une clé que seuls les essais lisent est morte pour
  l'utilisateur) ;
- un de ses ancêtres d'au moins deux segments figure dans une chaîne littérale (base passée à une fonction) ;
- une clé gabarit `` `prefixe.${…}` `` (ou une chaîne `"prefixe."` concaténée) couvre un de ses ancêtres et le reste de la
  clé, ou un de ses préfixes, figure dans une chaîne littérale (clé d'aide, vue de l'application…). Un espace de premier
  niveau seul (« integration ») ne suffit pas, sans quoi tout le reste d'un module passerait pour référencé.

Les codes d'erreur du client (`commun.erreur.<code>`) sont rattachés aux littéraux du serveur, qui les renvoie. Les suffixes
de pluriel d'i18next (_one, _other…) sont rattachés à la clé de base. Une clé construite à partir d'une énumération
(`"notification.courriel." + type`) reste signalée : c'est un faux positif connu, à écarter à la relecture.
"""
import argparse
import json
import re
import sys
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
CLIENT = RACINE / "frontend" / "src"
RESSOURCES_CLIENT = CLIENT / "commun" / "i18n" / "ressources" / "fr-CA.json"
SERVEUR = RACINE / "backend" / "src" / "main" / "java"
MESSAGES = RACINE / "backend" / "src" / "main" / "resources" / "messages.properties"
ERREURS_CLIENT = "commun.erreur"

LITTERAL = re.compile(r'"((?:[^"\\\n]|\\.)*)"|\'((?:[^\'\\\n]|\\.)*)\'|`([^`]*)`')
GABARIT = re.compile(r"`([A-Za-z][\w-]*(?:\.[\w-]+)*)\.\$\{")
CLE_TRONQUEE = re.compile(r"[A-Za-z][\w-]*(?:\.[\w-]+)*\.")
PLURIEL = re.compile(r"_(zero|one|two|few|many|other)$")


class Corpus:
    """Chaînes littérales et préfixes de clés gabarits d'un ensemble de fichiers de production."""

    def __init__(self, fichiers):
        self.litteraux, self.gabarits = set(), set()
        for fichier in fichiers:
            texte = fichier.read_text(encoding="utf-8")
            for match in LITTERAL.finditer(texte):
                self.litteraux.add(next(groupe for groupe in match.groups() if groupe is not None))
            self.gabarits.update(GABARIT.findall(texte))
        self.gabarits.update(litteral[:-1] for litteral in self.litteraux if CLE_TRONQUEE.fullmatch(litteral))


def fichiers_client():
    for fichier in CLIENT.rglob("*"):
        if fichier.suffix in {".ts", ".tsx"} and ".test." not in fichier.name and "/src/test/" not in fichier.as_posix():
            yield fichier


def fichiers_serveur():
    yield from SERVEUR.rglob("*.java")


def aplatir(objet, prefixe=""):
    if isinstance(objet, dict):
        for cle, valeur in objet.items():
            yield from aplatir(valeur, f"{prefixe}.{cle}" if prefixe else cle)
    else:
        yield prefixe, objet if isinstance(objet, str) else json.dumps(objet, ensure_ascii=False)


def cles_client():
    return dict(aplatir(json.loads(RESSOURCES_CLIENT.read_text(encoding="utf-8"))))


def cles_serveur():
    cles = {}
    for ligne in MESSAGES.read_text(encoding="utf-8").splitlines():
        if ligne.strip() and not ligne.startswith("#") and "=" in ligne:
            cle, valeur = ligne.split("=", 1)
            cles[cle.strip()] = valeur
    return cles


def prefixes(segments):
    return [".".join(segments[:taille]) for taille in range(1, len(segments) + 1)]


class Analyse:
    """Décide si une clé est référencée ; `codes` fournit les littéraux des clés gabarits dont la suite vient d'ailleurs."""

    def __init__(self, cles, corpus, codes=None):
        self.cles, self.corpus, self.codes = cles, corpus, codes or {}
        self.espaces = frozenset(cle.split(".", 1)[0] for cle in cles)

    def est_referencee(self, cle):
        segments = PLURIEL.sub("", cle).split(".")
        litteraux = self.corpus.litteraux
        if ".".join(segments) in litteraux or any(ancetre in litteraux for ancetre in prefixes(segments)[1:-1]):
            return True
        return any(self._gabarit_couvre(segments, taille) for taille in range(1, len(segments)))

    def _gabarit_couvre(self, segments, taille):
        prefixe = ".".join(segments[:taille])
        if prefixe not in self.corpus.gabarits:
            return False
        litteraux = self.codes.get(prefixe, self.corpus.litteraux)
        candidats = [candidat for candidat in prefixes(segments[taille:]) if candidat not in self.espaces]
        return any(candidat in litteraux for candidat in candidats) or ".".join(segments[taille:]) in litteraux

    def non_referencees(self, motif=None):
        for cle, valeur in self.cles.items():
            if motif and not (motif.search(cle) or motif.search(valeur)):
                continue
            if not self.est_referencee(cle):
                yield cle


def analyses():
    client, serveur = Corpus(fichiers_client()), Corpus(fichiers_serveur())
    codes = {ERREURS_CLIENT: client.litteraux | serveur.litteraux}
    return {
        "client fr-CA.json": Analyse(cles_client(), client, codes),
        "serveur messages.properties": Analyse(cles_serveur(), serveur),
    }


def main():
    parametres = argparse.ArgumentParser(description=__doc__.splitlines()[1])
    parametres.add_argument("--motif", help="expression régulière (insensible à la casse) sur la clé ou le texte")
    arguments = parametres.parse_args()
    motif = re.compile(arguments.motif, re.IGNORECASE) if arguments.motif else None
    total = 0
    for nom, analyse in analyses().items():
        trouvees = list(analyse.non_referencees(motif))
        total += len(trouvees)
        print(f"## {nom} : {len(trouvees)} clé(s) non référencée(s)")
        print("\n".join(trouvees))
    return 1 if total else 0


if __name__ == "__main__":
    sys.exit(main())
