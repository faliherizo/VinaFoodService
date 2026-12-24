import type {
  Controles, CoutChoix, CoutPrevisionnel, DenreeGabarit, GabaritMets, MetsClasse, ModificationMenu, ParametresCout, ReferenceMenu,
  ReferencesMenu, Regle, RepasCompose, SaisieRegle, SaisieRepas, Strategie, Substitution, ValidationCycle, VarianteServie,
} from "../../domaine/modele/Composition";
import type { PageListe } from "../../domaine/modele/Cycle";
import type {
  ControlesDto, CoutChoixDto, CoutPrevisionnelDto, DenreeGabaritDto, GabaritMetsDto, MetsDto, ModificationMenuDto, PageDto,
  ParametresCoutDto, ReferenceMenuDto, ReferencesMenuDto, RegleDto, RepasDto, StrategieDto, SubstitutionDto, ValidationDto,
  VarianteServieDto,
} from "../dto/CompositionDto";

/** Substitutions triées par rang ; une liste absente vaut une liste vide. */
function versSubstitutions(dtos: readonly SubstitutionDto[] | null | undefined): readonly Substitution[] {
  return [...(dtos ?? [])].sort((a, b) => a.rang - b.rang).map((sub) => ({ rang: sub.rang, denreeId: sub.denreeId }));
}

/** Variantes servies ; une liste absente vaut une liste vide. */
export function versVariantes(dtos: readonly VarianteServieDto[] | null | undefined): readonly VarianteServie[] {
  return (dtos ?? []).map((dto) => ({ recetteId: dto.recetteId, substitutions: versSubstitutions(dto.substitutions) }));
}

/** Repas triés par jour puis par type ; un champ absent du JSON devient `null`, une liste absente une liste vide. */
export function versRepas(dtos: readonly RepasDto[] | null | undefined): readonly RepasCompose[] {
  return [...(dtos ?? [])].sort((a, b) => a.jour - b.jour || a.typeRepasId.localeCompare(b.typeRepasId)).map((dto) => ({
    jour: dto.jour, typeRepasId: dto.typeRepasId,
    choix: (dto.choix ?? []).map((mets) => ({ id: mets.id, nom: mets.nom ?? null, typePlatId: mets.typePlatId ?? null, estActif: mets.estActif })),
    variantes: versVariantes(dto.variantes),
  }));
}

function ouNul(valeur: string | null | undefined): string | null {
  return valeur ?? null;
}

/** Validation absente du JSON (cycle jamais soumis) : tous ses champs à `null`. */
export function versValidation(dto: ValidationDto | null | undefined): ValidationCycle {
  const lue: ValidationDto = dto ?? {};
  return { soumisPar: ouNul(lue.soumisPar), soumisLe: ouNul(lue.soumisLe), decidePar: ouNul(lue.decidePar), decideLe: ouNul(lue.decideLe),
    commentaire: ouNul(lue.commentaire) };
}

function versReference(dto: ReferenceMenuDto): ReferenceMenu {
  return { id: dto.id, code: dto.code, libelles: dto.libelles, estEnVigueur: dto.estEnVigueur };
}

export function versReferences(dto: ReferencesMenuDto): ReferencesMenu {
  return { typesRepas: (dto.typesRepas ?? []).map(versReference), familles: (dto.familles ?? []).map(versReference),
    typesPlat: (dto.typesPlat ?? []).map(versReference) };
}

export function versPage<D, M>(dto: PageDto<D>, versModele: (element: D) => M): PageListe<M> {
  return { elements: dto.elements.map(versModele), page: dto.page, totalPages: dto.totalPages };
}

export function versMets(dto: MetsDto): MetsClasse {
  return { id: dto.id, nom: dto.nom, typePlatId: dto.typePlatId ?? null, familles: [...(dto.familles ?? [])], version: dto.version };
}

export function versStrategie(dto: StrategieDto): Strategie {
  return { code: dto.code, parametres: dto.parametres, parametresExiges: dto.parametresExiges, seuilMinimum: dto.seuilMinimum ?? null,
    seuilMaximum: dto.seuilMaximum ?? null };
}

export function versRegle(dto: RegleDto): Regle {
  const parametres = dto.parametres;
  return { id: dto.id, strategie: dto.strategie, severite: dto.severite, estActive: dto.estActive, version: dto.version,
    parametres: { familles: [...(parametres.familles ?? [])], accords: [...(parametres.accords ?? [])], seuil: parametres.seuil ?? null,
      typesRepas: [...(parametres.typesRepas ?? [])], typesPlat: [...(parametres.typesPlat ?? [])] } };
}

/** Le seuil saisi vide est envoyé `null` : le serveur nomme le paramètre manquant. */
export function versDemandeRegle(saisie: SaisieRegle): unknown {
  return { strategie: saisie.strategie, severite: saisie.severite, estActive: saisie.estActive,
    parametres: { familles: saisie.familles, accords: saisie.accords, seuil: saisie.seuil.trim() === "" ? null : Number(saisie.seuil), typesRepas: saisie.typesRepas,
      typesPlat: saisie.typesPlat } };
}

/** Un motif vide n'est pas envoyé (`null`) ; une variante sans substitution non plus (le mets est servi tel que prévu). */
export function versDemandeRepas(saisie: SaisieRepas): unknown {
  return { jour: saisie.jour, typeRepasId: saisie.typeRepasId, choix: saisie.choix,
    variantes: saisie.variantes.filter((variante) => variante.substitutions.length > 0),
    motif: saisie.motif.trim() === "" ? null : saisie.motif };
}

export function versControles(dto: ControlesDto): Controles {
  return { date: dto.date, estBloquant: dto.estBloquant, regles: dto.regles.map((regle) => ({
    regleId: regle.regleId, strategie: regle.strategie, severite: regle.severite, statut: regle.statut,
    violations: (regle.violations ?? []).map((violation) => ({ jour: violation.jour, typeRepasId: violation.typeRepasId,
      mets: [...(violation.mets ?? [])], facteurs: [...(violation.facteurs ?? [])] })),
    facteurs: [...(regle.facteurs ?? [])],
  })) };
}

function versCoutChoix(dto: CoutChoixDto): CoutChoix {
  return { recetteId: dto.recetteId, substitutions: versSubstitutions(dto.substitutions), coutParPortion: dto.coutParPortion ?? null, estPartiel: dto.estPartiel, cause: dto.cause ?? null, part: dto.part };
}

/** Facteurs absents (serveur antérieur à VF-89) : la règle appliquée, sans repas compté. */
export function versCoutPrevisionnel(dto: CoutPrevisionnelDto): CoutPrevisionnel {
  return { date: dto.date, regle: dto.regle, cout: dto.cout, estPartiel: dto.estPartiel, moyenneParJour: dto.moyenneParJour,
    facteurs: dto.facteurs ?? { strategie: dto.regle, repasParPopularite: 0, repasPartsEgales: 0 },
    jours: (dto.jours ?? []).map((jour) => ({ jour: jour.jour, cout: jour.cout, estPartiel: jour.estPartiel,
      repas: (jour.repas ?? []).map((repas) => ({ typeRepasId: repas.typeRepasId, cout: repas.cout, estPartiel: repas.estPartiel,
        ponderation: repas.ponderation ?? "PARTS_EGALES", choix: (repas.choix ?? []).map(versCoutChoix) })) })),
    metsIncomplets: [...(dto.metsIncomplets ?? [])] };
}

export function versModification(dto: ModificationMenuDto): ModificationMenu {
  return { jour: dto.jour, typeRepasId: dto.typeRepasId, avant: [...(dto.avant ?? [])], apres: [...(dto.apres ?? [])],
    variantesAvant: versVariantes(dto.variantesAvant), variantesApres: versVariantes(dto.variantesApres),
    motif: dto.motif ?? null, auteur: dto.auteur, le: dto.le };
}

function versDenree(dto: DenreeGabaritDto): DenreeGabarit {
  return { id: dto.id, nom: dto.nom ?? null };
}

export function versGabarit(dto: GabaritMetsDto): GabaritMets {
  return { recetteId: dto.recetteId, version: dto.version, composantes: (dto.composantes ?? []).map((composante) => ({
    rang: composante.rang, prevue: versDenree(composante.prevue), substituts: (composante.substituts ?? []).map(versDenree) })) };
}

export function versParametresCout(dto: ParametresCoutDto): ParametresCout {
  return { strategie: dto.strategie, version: dto.version, appliquee: dto.appliquee, strategies: [...(dto.strategies ?? [])] };
}
