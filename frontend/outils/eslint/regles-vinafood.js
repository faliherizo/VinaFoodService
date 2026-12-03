/**
 * Règles ESLint locales de la plateforme VinaFoodService (reprises des outils de l équipe Vina) (normes de développement §3 et §6.2, guide d'architecture §5–§6).
 *
 * - `vinafood/nommage` : une responsabilité = un dossier ; le nom d'un fichier correspond au dossier qui le contient,
 *   et inversement (un `mappeur…` ne vit que dans `infrastructure/mappeur`, une `Page…` que dans `ui/page`, etc.).
 *   Un dossier absent du catalogue est refusé.
 * - `vinafood/structure-aaa` : chaque `it`/`test` suit Arrange / Act / Assert, marqueurs explicites dans l'ordre,
 *   une seule instruction dans « Act », « Act & Assert » réservé aux rejets attendus, aucune logique (if, boucle, try).
 */
import path from "node:path";

const PASCAL = /^[A-Z][A-Za-z0-9]*$/;
const CAMEL = /^[a-z][A-Za-z0-9]*$/;
const HOOK = /^use[A-Z][A-Za-z0-9]*$/;

/** Catalogue des dossiers (guide §5) : motif du chemin, extensions admises, motif du nom (sans extension). */
const CATALOGUE = [
  { dossier: /^src\/[a-z]+\/domaine\/modele$/, extensions: [".ts"], nom: PASCAL, attendu: "NomMetier.ts" },
  { dossier: /^src\/[a-z]+\/domaine\/regle$/, extensions: [".ts"], nom: CAMEL, attendu: "verbeOuNom.ts" },
  { dossier: /^src\/[a-z]+\/domaine\/erreur$/, extensions: [".ts"], nom: /^(Erreurs|Codes)[A-Z][A-Za-z0-9]*$/, attendu: "Erreurs….ts ou Codes….ts" },
  { dossier: /^src\/[a-z]+\/application\/port$/, extensions: [".ts"], nom: PASCAL, attendu: "NomDuPort.ts" },
  { dossier: /^src\/[a-z]+\/application\/cas-utilisation$/, extensions: [".ts"], nom: HOOK, attendu: "use….ts" },
  { dossier: /^src\/[a-z]+\/application\/cle$/, extensions: [".ts"], nom: /^cles[A-Z][A-Za-z0-9]*$/, attendu: "cles….ts" },
  { dossier: /^src\/[a-z]+\/application\/formulaire$/, extensions: [".ts"], nom: HOOK, attendu: "use….ts" },
  { dossier: /^src\/[a-z]+\/infrastructure\/http$/, extensions: [".ts"], nom: /^[A-Z][A-Za-z0-9]*Http[A-Za-z0-9]*$/, attendu: "…Http….ts" },
  { dossier: /^src\/[a-z]+\/infrastructure\/dto$/, extensions: [".ts"], nom: /^[A-Z][A-Za-z0-9]*Dto$/, attendu: "…Dto.ts" },
  { dossier: /^src\/[a-z]+\/infrastructure\/mappeur$/, extensions: [".ts"], nom: /^mappeur[A-Z][A-Za-z0-9]*$/, attendu: "mappeur….ts" },
  { dossier: /^src\/[a-z]+\/infrastructure\/traducteur$/, extensions: [".ts"], nom: /^traducteur[A-Z][A-Za-z0-9]*$/, attendu: "traducteur….ts" },
  { dossier: /^src\/commun\/infrastructure\/authentification$/, extensions: [".ts"], nom: /^(Authentification[A-Z][A-Za-z0-9]*|creerGestionnaireOidc)$/, attendu: "Authentification….ts" },
  { dossier: /^src\/commun\/infrastructure\/locataire$/, extensions: [".ts"], nom: /^ResolveurLocataire[A-Z][A-Za-z0-9]*$/, attendu: "ResolveurLocataire….ts" },
  { dossier: /^src\/commun\/infrastructure\/stockage$/, extensions: [".ts"], nom: /^Stockage[A-Z][A-Za-z0-9]*$/, attendu: "Stockage….ts" },
  { dossier: /^src\/commun\/infrastructure\/horloge$/, extensions: [".ts"], nom: /^Horloge[A-Z][A-Za-z0-9]*$/, attendu: "Horloge….ts" },
  { dossier: /^src\/[a-z]+\/ui\/page$/, extensions: [".tsx"], nom: /^Page[A-Z][A-Za-z0-9]*$/, attendu: "Page….tsx" },
  { dossier: /^src\/[a-z]+\/ui\/modale$/, extensions: [".tsx"], nom: /^Modale[A-Z][A-Za-z0-9]*$/, attendu: "Modale….tsx" },
  { dossier: /^src\/[a-z]+\/ui\/composant$/, extensions: [".tsx", ".ts"], nom: /^([A-Z][A-Za-z0-9]*|use[A-Z][A-Za-z0-9]*)$/, attendu: "Composant.tsx ou use….ts" },
  { dossier: /^src\/commun\/ui\/gabarit$/, extensions: [".tsx"], nom: PASCAL, attendu: "Composant.tsx" },
  { dossier: /^src\/commun\/ui\/theme$/, extensions: [".ts"], nom: CAMEL, attendu: "utilitaire.ts" },
  { dossier: /^src\/commun\/i18n\/configuration$/, extensions: [".ts"], nom: /^(creerI18n[A-Za-z0-9]*|Langue[A-Z][A-Za-z0-9]*)$/, attendu: "creerI18n….ts ou Langue….ts" },
  { dossier: /^src\/commun\/i18n\/formatage$/, extensions: [".ts"], nom: /^(formater[A-Z][A-Za-z0-9]*|use[A-Z][A-Za-z0-9]*)$/, attendu: "formater….ts ou use….ts" },
  { dossier: /^src\/commun\/i18n\/traducteur$/, extensions: [".ts"], nom: /^traducteur[A-Z][A-Za-z0-9]*$/, attendu: "traducteur….ts" },
  { dossier: /^src\/app\/composition$/, extensions: [".ts"], nom: CAMEL, attendu: "verbeOuNom.ts" },
  { dossier: /^src\/app\/routes$/, extensions: [".tsx"], nom: /^routes$/, attendu: "routes.tsx" },
  { dossier: /^src\/app\/demarrage$/, extensions: [".tsx", ".ts"], nom: /^(main|Application|vite-env)$/, attendu: "main, Application ou vite-env" },
];

/**
 * Sens inverse : un nom porteur d'une responsabilité ne vit que dans son dossier. `sauf` nomme une à une les exceptions :
 * le port `ClientHttp` (application) décrit le transport, il n'en est pas un adaptateur.
 */
const RESIDENCES = [
  { nom: /^Page[A-Z]/, dossiers: [/\/ui\/page$/], responsabilite: "page" },
  { nom: /^Modale[A-Z]/, dossiers: [/\/ui\/modale$/, /^src\/commun\/ui\/composant$/], responsabilite: "modale" },
  { nom: /^mappeur[A-Z]/, dossiers: [/\/infrastructure\/mappeur$/], responsabilite: "mappeur" },
  { nom: /^traducteur[A-Z]/, dossiers: [/\/infrastructure\/traducteur$/, /^src\/commun\/i18n\/traducteur$/], responsabilite: "traducteur" },
  { nom: /Dto$/, dossiers: [/\/infrastructure\/dto$/], responsabilite: "dto" },
  { nom: /^[A-Z][A-Za-z0-9]*Http/, dossiers: [/\/infrastructure\/http$/], responsabilite: "adaptateur HTTP", sauf: ["ClientHttp"] },
  { nom: /^Erreurs[A-Z]/, dossiers: [/\/domaine\/erreur$/], responsabilite: "erreur métier" },
  { nom: /^cles[A-Z]/, dossiers: [/\/application\/cle$/], responsabilite: "clé de cache" },
];

/** `PageUnites.pagination.test.tsx` → racine `PageUnites`, extension `.tsx`. */
function decomposer(fichier) {
  const nom = path.basename(fichier);
  const racine = nom.slice(0, nom.indexOf("."));
  const extension = nom.endsWith(".d.ts") ? ".ts" : path.extname(nom);
  return { racine, extension };
}

const nommage = {
  meta: {
    type: "problem",
    docs: { description: "Un dossier = une responsabilité : nom de fichier conforme au dossier, dans les deux sens." },
    schema: [],
    messages: {
      horsCatalogue: "Dossier hors du catalogue d'architecture (guide 06 §5) : « {{dossier}} ».",
      nomInvalide: "Dans « {{dossier}} », le fichier doit s'appeler {{attendu}} (reçu : « {{fichier}} »).",
      residence: "Un fichier « {{fichier}} » ({{responsabilite}}) ne peut vivre que dans son dossier de responsabilité, pas dans « {{dossier}} ».",
    },
  },
  create(context) {
    const relatif = path.relative(context.cwd, context.filename).split(path.sep).join("/");
    const dossier = path.posix.dirname(relatif);
    if (!relatif.startsWith("src/") || dossier === "src/test") return {};
    return {
      Program(noeud) {
        const fichier = path.posix.basename(relatif);
        const { racine, extension } = decomposer(relatif);
        const regle = CATALOGUE.find((candidate) => candidate.dossier.test(dossier));
        if (regle === undefined) {
          context.report({ node: noeud, messageId: "horsCatalogue", data: { dossier } });
          return;
        }
        if (!regle.extensions.includes(extension) || !regle.nom.test(racine)) {
          context.report({ node: noeud, messageId: "nomInvalide", data: { dossier, attendu: regle.attendu, fichier } });
        }
        const residence = RESIDENCES.find((candidate) => candidate.nom.test(racine) && !(candidate.sauf ?? []).includes(racine));
        if (residence !== undefined && !residence.dossiers.some((motif) => motif.test(dossier))) {
          context.report({ node: noeud, messageId: "residence", data: { fichier, responsabilite: residence.responsabilite, dossier } });
        }
      },
    };
  },
};

const ARRANGE = "Arrange";
const ACT = "Act";
const ASSERT = "Assert";
const ACT_ASSERT = "Act & Assert";
const MARQUEURS = [ARRANGE, ACT, ASSERT, ACT_ASSERT];
const SEQUENCES_VALIDES = [
  [ARRANGE, ACT, ASSERT],
  [ACT, ASSERT],
  [ARRANGE, ACT_ASSERT],
  [ACT_ASSERT],
].map((sequence) => sequence.join(" › "));

const FONCTIONS_DE_TEST = new Set(["it", "test"]);
const NOEUDS_DE_LOGIQUE = new Set([
  "IfStatement", "ForStatement", "ForInStatement", "ForOfStatement", "WhileStatement", "DoWhileStatement",
  "TryStatement", "SwitchStatement",
]);
const NOEUDS_DE_FONCTION = new Set(["ArrowFunctionExpression", "FunctionExpression", "FunctionDeclaration"]);

/** `it(...)`, `it.only(...)`, `it.each(...)(...)`, `test.skip(...)` : renvoie vrai si l'appel déclare un test. */
function estDeclarationDeTest(appel) {
  const cible = appel.callee.type === "CallExpression" ? appel.callee.callee : appel.callee;
  if (cible.type === "Identifier") return FONCTIONS_DE_TEST.has(cible.name);
  return cible.type === "MemberExpression" && cible.object.type === "Identifier" && FONCTIONS_DE_TEST.has(cible.object.name);
}

function corpsDuTest(appel) {
  const rappel = [...appel.arguments].reverse().find((argument) => NOEUDS_DE_FONCTION.has(argument.type));
  return rappel !== undefined && rappel.body.type === "BlockStatement" ? rappel.body : null;
}

/** Parcourt un nœud sans descendre dans les fonctions imbriquées (faux serveurs, rappels de `waitFor`…). */
function parcourir(noeud, visiter) {
  visiter(noeud);
  for (const [cle, valeur] of Object.entries(noeud)) {
    if (cle === "parent") continue;
    const enfants = Array.isArray(valeur) ? valeur : [valeur];
    for (const enfant of enfants) {
      if (enfant !== null && typeof enfant === "object" && typeof enfant.type === "string" && !NOEUDS_DE_FONCTION.has(enfant.type)) {
        parcourir(enfant, visiter);
      }
    }
  }
}

function estBoucleForEach(noeud) {
  return noeud.type === "CallExpression" && noeud.callee.type === "MemberExpression"
    && noeud.callee.property.type === "Identifier" && noeud.callee.property.name === "forEach";
}

function marqueursDu(corps, sourceCode) {
  return sourceCode.getCommentsInside(corps)
    .filter((commentaire) => commentaire.type === "Line" && MARQUEURS.includes(commentaire.value.trim()))
    .map((commentaire) => ({ nom: commentaire.value.trim(), debut: commentaire.range[0], commentaire }));
}

function sectionsDu(corps, marqueurs) {
  return marqueurs.map((marqueur, rang) => {
    const fin = marqueurs[rang + 1]?.debut ?? corps.range[1];
    const instructions = corps.body.filter((instruction) => instruction.range[0] > marqueur.debut && instruction.range[0] < fin);
    return { ...marqueur, instructions };
  });
}

function verifierStructure(context, corps) {
  const sourceCode = context.sourceCode;
  const marqueurs = marqueursDu(corps, sourceCode);
  const sequence = marqueurs.map((marqueur) => marqueur.nom).join(" › ");
  if (!SEQUENCES_VALIDES.includes(sequence)) {
    context.report({ node: corps, messageId: "sequence", data: { sequence: sequence === "" ? "aucun marqueur" : sequence } });
    return;
  }
  const avantPremier = corps.body.filter((instruction) => instruction.range[0] < marqueurs[0].debut);
  if (avantPremier.length > 0) context.report({ node: avantPremier[0], messageId: "horsSection" });
  for (const section of sectionsDu(corps, marqueurs)) {
    if (section.instructions.length === 0) {
      context.report({ loc: section.commentaire.loc, messageId: "sectionVide", data: { section: section.nom } });
    } else if (section.nom === ACT && section.instructions.length > 1) {
      context.report({ node: section.instructions[1], messageId: "plusieursActions" });
    } else if (section.nom === ACT_ASSERT && !/\.rejects\b|\.toThrow/.test(section.instructions.map((i) => sourceCode.getText(i)).join("\n"))) {
      context.report({ loc: section.commentaire.loc, messageId: "actAssertSansRejet" });
    }
  }
}

function verifierAbsenceDeLogique(context, corps) {
  parcourir(corps, (noeud) => {
    if (NOEUDS_DE_LOGIQUE.has(noeud.type) || estBoucleForEach(noeud)) context.report({ node: noeud, messageId: "logique" });
  });
}

const structureAaa = {
  meta: {
    type: "problem",
    docs: { description: "Chaque test suit Arrange / Act / Assert (normes §6.2)." },
    schema: [],
    messages: {
      sequence: "Marqueurs AAA attendus dans l'ordre « // Arrange » (facultatif), « // Act », « // Assert » — ou « // Act & Assert » ; trouvé : {{sequence}}.",
      horsSection: "Instruction avant le premier marqueur : la placer sous « // Arrange ».",
      sectionVide: "La section « {{section}} » est vide.",
      plusieursActions: "Une seule action par test : la section « // Act » contient plusieurs instructions (découper en plusieurs tests).",
      actAssertSansRejet: "« // Act & Assert » est réservé à un rejet ou une exception attendus (`.rejects`, `toThrow`).",
      logique: "Aucune logique dans un test (if, boucle, try, switch, forEach) : utiliser `it.each`.",
    },
  },
  create(context) {
    return {
      CallExpression(appel) {
        if (!estDeclarationDeTest(appel)) return;
        const corps = corpsDuTest(appel);
        if (corps === null) return;
        verifierStructure(context, corps);
        verifierAbsenceDeLogique(context, corps);
      },
    };
  },
};

export default {
  meta: { name: "eslint-plugin-vinafood", version: "1.0.0" },
  rules: { nommage, "structure-aaa": structureAaa },
};
