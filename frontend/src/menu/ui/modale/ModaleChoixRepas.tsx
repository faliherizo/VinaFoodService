import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useComposerRepas, useMets, usePopularites, useVariantesMets } from "../../application/cas-utilisation/useComposition";
import type { DenreeGabarit, GabaritMets, PopulariteRepas, ReferencesMenu, VarianteServie } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import { CHOIX_MAXIMUM, deplacer, libelleDe, recommandesEcartes, repasDe, variantesSaisies } from "../../domaine/regle/composition";
import { formaterPopularite, populariteDuRepas, texteFacteurPopularite } from "../../domaine/regle/popularite";
import { FiltreTypePlat } from "../composant/FiltreTypePlat";

interface Proprietes {
  readonly cycle: Cycle;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly references: ReferencesMenu;
  readonly onRecharger: () => void;
  readonly enRechargement: boolean;
  readonly onFermer: () => void;
}

interface Choix {
  readonly id: string;
  readonly nom: string;
}

interface ProprietesListe {
  readonly choix: readonly Choix[];
  /** Mets placés par une recommandation acceptée (VF-90), dits « recommandé ». */
  readonly recommandes: readonly string[];
  readonly erreur: unknown;
  readonly onChanger: (choix: readonly Choix[]) => void;
}

/** Choix courants dans l'ordre servi : monter, descendre, retirer par boutons (aucun glisser-déposer, 2.5.7). */
function ListeChoix({ choix, recommandes, erreur, onChanger }: ProprietesListe) {
  const { t } = useTranslation();
  if (choix.length === 0) return <p>{t("menu.choix.aucun")}</p>;
  return (
    <ol className="composition" aria-label={t("menu.choix.liste")}>
      {choix.map((element, rang) => {
        const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(`choix[${String(rang)}]`) : undefined;
        return (
          <li key={element.id}>
            <span>{element.nom}</span>
            {recommandes.includes(element.id) && <span className="mets-recommande">{t("menu.grille.recommande")}</span>}
            {code !== undefined && <span className="erreur-champ">{t(`commun.erreur.${code}`)}</span>}
            <span className="actions">
              <button type="button" disabled={rang === 0} onClick={() => onChanger(deplacer(choix, rang, -1))}>
                {t("menu.choix.monter", { nom: element.nom })}
              </button>
              <button type="button" disabled={rang === choix.length - 1} onClick={() => onChanger(deplacer(choix, rang, 1))}>
                {t("menu.choix.descendre", { nom: element.nom })}
              </button>
              <button type="button" onClick={() => onChanger(choix.filter((autre) => autre.id !== element.id))}>
                {t("menu.choix.retirer", { nom: element.nom })}
              </button>
            </span>
          </li>
        );
      })}
    </ol>
  );
}

interface ProprietesAjout {
  readonly references: ReferencesMenu;
  readonly choix: readonly Choix[];
  readonly onAjouter: (choix: Choix) => void;
}

/** Mets du bottin, par type de plat et par page ; un mets déjà choisi ne se propose plus, ni au-delà de 8 choix. */
function AjoutMets({ references, choix, onAjouter }: ProprietesAjout) {
  const { t } = useTranslation();
  const [typePlatId, setTypePlatId] = useState("");
  const [page, setPage] = useState(1);
  const mets = useMets(typePlatId, page);
  const estPlein = choix.length >= CHOIX_MAXIMUM;
  return (
    <fieldset>
      <legend>{t("menu.choix.ajouter")}</legend>
      <FiltreTypePlat typesPlat={references.typesPlat} valeur={typePlatId} onChanger={(type) => { setTypePlatId(type); setPage(1); }} />
      {estPlein && <p>{t("menu.choix.plein", { maximum: CHOIX_MAXIMUM })}</p>}
      {mets.isPending && <p role="status">{t("commun.chargement")}</p>}
      {mets.isError && <AlerteErreur erreur={mets.error} />}
      {mets.data !== undefined && (
        <>
          {mets.data.elements.length === 0 ? <p>{t("menu.choix.aucunMets")}</p> : (
            <ul className="liste-actions">
              {mets.data.elements.map((element) => (
                <li key={element.id}>
                  <button type="button" disabled={estPlein || choix.some((autre) => autre.id === element.id)}
                    onClick={() => onAjouter({ id: element.id, nom: element.nom })}>
                    {t("menu.choix.ajouterMets", { nom: element.nom })}
                  </button>
                </li>
              ))}
            </ul>
          )}
          <Pagination page={mets.data.page} totalPages={mets.data.totalPages} onChanger={setPage} />
        </>
      )}
    </fieldset>
  );
}

interface ProprietesPopularite {
  readonly repas: PopulariteRepas;
  readonly noms: ReadonlyMap<string, string>;
  readonly references: ReferencesMenu;
}

/** Parts prévues des mets typés du repas enregistré, repli annoncé, puis les facteurs écrits (ADR 0104). */
function DetailPopularite({ repas, noms, references }: ProprietesPopularite) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <p>{t("menu.popularite.reference", { date: formaterDateCivile(repas.dateReference, i18n.language) })}</p>
      {!repas.estimee && <p>{t("popularite.nonEstimee")}</p>}
      {repas.estimee && repas.repli && <p>{t("popularite.repli")}</p>}
      {repas.estimee && (
        <ul>
          {repas.mets.flatMap((mets) => (mets.popularite === null ? [] : [{ id: mets.recetteId, part: mets.popularite }])).map((mets) => (
            <li key={mets.id}>{t("menu.popularite.part", { nom: noms.get(mets.id) ?? t("menu.grille.metsInactif"),
              popularite: formaterPopularite(mets.part, i18n.language) })}</li>
          ))}
        </ul>
      )}
      <ul className="liste-facteurs" aria-label={t("menu.popularite.facteurs")}>
        {repas.facteurs.map((facteur) => {
          const texte = texteFacteurPopularite(facteur, references.typesPlat, i18n.language);
          return <li key={facteur.source}>{t(texte.cle, texte.valeurs)}</li>;
        })}
      </ul>
    </>
  );
}

interface ProprietesSection {
  readonly cycle: Cycle;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly references: ReferencesMenu;
}

/** Section « Popularité prévue » du repas tel qu'il est enregistré (EF-24) : aide à composer, jamais une contrainte. */
function SectionPopularite({ cycle, jour, typeRepasId, references }: ProprietesSection) {
  const { t } = useTranslation();
  const popularites = usePopularites(cycle.id);
  const repas = populariteDuRepas(popularites.data, jour, typeRepasId);
  const noms = new Map((repasDe(cycle.repas, jour, typeRepasId)?.choix ?? [])
    .flatMap((mets) => (mets.nom === null ? [] : [[mets.id, mets.nom] as const])));
  return (
    <section aria-labelledby="titre-popularite-repas">
      <h3 id="titre-popularite-repas">{t("menu.popularite.titre")}</h3>
      {popularites.isPending && <p role="status">{t("commun.chargement")}</p>}
      {popularites.isError && <AlerteErreur erreur={popularites.error} />}
      {popularites.isSuccess && (repas === undefined ? <p>{t("menu.popularite.aucune")}</p>
        : <DetailPopularite repas={repas} noms={noms} references={references} />)}
    </section>
  );
}

/** Rang → denrée retenue, par mets ; seuls les mets en variante y figurent. */
type ChoixVariantes = ReadonlyMap<string, ReadonlyMap<number, string>>;

function choixInitiaux(variantes: readonly VarianteServie[]): ChoixVariantes {
  return new Map(variantes.map((variante) => [variante.recetteId, new Map(variante.substitutions.map((sub) => [sub.rang, sub.denreeId]))]));
}

interface ProprietesVariantes {
  readonly choix: readonly Choix[];
  readonly variantes: ChoixVariantes;
  readonly erreur: unknown;
  readonly onChanger: (variantes: ChoixVariantes) => void;
  readonly onGabarits: (gabarits: readonly GabaritMets[]) => void;
}

function nomDenree(denree: DenreeGabarit, inconnue: string): string {
  return denree.nom ?? inconnue;
}

interface ProprietesGabarit {
  readonly mets: Choix;
  readonly gabarit: GabaritMets;
  readonly retenues: ReadonlyMap<number, string> | undefined;
  readonly code: string | undefined;
  readonly onChoisir: (rang: number, denreeId: string) => void;
}

/** Composantes substituables d'un gabarit choisi : une liste par composante, la denrée prévue d'abord ; l'erreur sous la légende. */
function VarianteDuGabarit({ mets, gabarit, retenues, code, onChoisir }: ProprietesGabarit) {
  const { t } = useTranslation();
  const inconnue = t("menu.variante.denreeInconnue");
  return (
    <fieldset>
      <legend>{mets.nom}</legend>
      {gabarit.composantes.map((composante) => {
        const id = `variante-${mets.id}-${String(composante.rang)}`;
        return (
          <p key={composante.rang} className="champ">
            <label htmlFor={id}>{t("menu.variante.composante", { prevue: nomDenree(composante.prevue, inconnue) })}</label>
            <select id={id} value={retenues?.get(composante.rang) ?? composante.prevue.id}
              onChange={(evenement) => onChoisir(composante.rang, evenement.currentTarget.value)}>
              <option value={composante.prevue.id}>{t("menu.variante.prevue", { nom: nomDenree(composante.prevue, inconnue) })}</option>
              {composante.substituts.map((substitut) => (
                <option key={substitut.id} value={substitut.id}>{nomDenree(substitut, inconnue)}</option>
              ))}
            </select>
          </p>
        );
      })}
      {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </fieldset>
  );
}

/** Code d'erreur du serveur sur les substitutions de la variante envoyée pour ce mets, s'il y en a une. */
function erreurDeLaVariante(erreur: unknown, envoyees: readonly VarianteServie[], recetteId: string): string | undefined {
  const rang = envoyees.findIndex((variante) => variante.recetteId === recetteId);
  return erreur instanceof ErreurApi && rang >= 0 ? erreur.erreurDuChamp(`variantes[${String(rang)}].substitutions`) : undefined;
}

/**
 * Section « Variantes servies » (VF-89, EF-02) : pour chaque plat choisi qui est un gabarit, une liste par composante substituable
 * (la denrée prévue d'abord) ; le plat est chiffré au coût de sa variante.
 */
function SectionVariantes({ choix, variantes, erreur, onChanger, onGabarits }: ProprietesVariantes) {
  const { t } = useTranslation();
  const lus = useVariantesMets(choix.map((element) => element.id));
  const gabarits = lus.data ?? [];
  const envoyees = variantesSaisies(variantes, gabarits);
  const choisir = (recetteId: string, rang: number, denreeId: string) => {
    const suivante = new Map(variantes);
    suivante.set(recetteId, new Map(variantes.get(recetteId) ?? []).set(rang, denreeId));
    onGabarits(gabarits);
    onChanger(suivante);
  };
  if (choix.length === 0) return null;
  return (
    <section aria-labelledby="titre-variantes-repas">
      <h3 id="titre-variantes-repas">{t("menu.variante.titre")}</h3>
      {lus.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lus.isError && <AlerteErreur erreur={lus.error} />}
      {lus.isSuccess && gabarits.length === 0 && <p>{t("menu.variante.aucune")}</p>}
      {choix.flatMap((element) => {
        const gabarit = gabarits.find((candidat) => candidat.recetteId === element.id);
        return gabarit === undefined ? [] : [<VarianteDuGabarit key={element.id} mets={element} gabarit={gabarit}
          retenues={variantes.get(element.id)} code={erreurDeLaVariante(erreur, envoyees, element.id)}
          onChoisir={(rang, denreeId) => choisir(element.id, rang, denreeId)} />];
      })}
    </section>
  );
}

/** Erreur hors des champs : conflit de version (relire sans effacer la saisie), sinon le refus annoncé par son code. */
function ErreurComposition({ erreur, onRecharger, enRechargement }: { readonly erreur: Error; readonly onRecharger: () => void;
  readonly enRechargement: boolean }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  return <AlerteErreur erreur={erreur} />;
}

interface ProprietesMotif {
  /** Le repas écarte un mets recommandé : le motif est exigé (VF-90). */
  readonly motifRequis: boolean;
  readonly erreur: Error | null;
  readonly enCours: boolean;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
  readonly onEnvoyer: (evenement: SyntheticEvent<HTMLFormElement>) => void;
}

/** Motif de la modification et enregistrement du repas ; l'aide dit si le motif est exigé. */
function FormulaireMotif({ motifRequis, erreur, enCours, enRechargement, onRecharger, onEnvoyer }: ProprietesMotif) {
  const { t } = useTranslation();
  return (
    <form onSubmit={onEnvoyer} noValidate>
      <ChampFormulaire libelle={t("menu.choix.motif")} aide={motifRequis ? t("menu.choix.motifRequis") : t("menu.choix.aideMotif")}
        nom="motif" erreur={erreur} />
      {erreur !== null && <ErreurComposition erreur={erreur} enRechargement={enRechargement} onRecharger={onRecharger} />}
      <div className="actions">
        <button type="submit" disabled={enCours}>{t("menu.choix.enregistrer")}</button>
      </div>
    </form>
  );
}

/**
 * Modale « Choix du repas » (EF-18, EF-27) : choix du repas dans l'ordre servi (au plus 8), ajout depuis le bottin, motif
 * facultatif — exigé si un mets recommandé est écarté (VF-90) ; l'enregistrement remplace le repas sur la version lue, et le
 * remplacement est tracé.
 */
export function ModaleChoixRepas({ cycle, jour, typeRepasId, references, onRecharger, enRechargement, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const composition = useComposerRepas(cycle.id);
  const initiaux = (repasDe(cycle.repas, jour, typeRepasId)?.choix ?? [])
    .map((mets) => ({ id: mets.id, nom: mets.nom ?? t("menu.grille.metsInactif") }));
  const [choix, setChoix] = useState<readonly Choix[]>(initiaux);
  const [variantes, setVariantes] = useState<ChoixVariantes>(choixInitiaux(repasDe(cycle.repas, jour, typeRepasId)?.variantes ?? []));
  const [gabarits, setGabarits] = useState<readonly GabaritMets[]>([]);
  const repas = libelleDe(references.typesRepas, typeRepasId, i18n.language);
  const enregistre = repasDe(cycle.repas, jour, typeRepasId);
  const ecartes = recommandesEcartes(enregistre, choix.map((element) => element.id));
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = valeurDuChamp(new FormData(evenement.currentTarget), "motif");
    const ids = choix.map((element) => element.id);
    const gardees = new Map([...variantes].filter(([recetteId]) => ids.includes(recetteId)));
    const servies = gabarits.length > 0 ? variantesSaisies(gardees, gabarits)
      : (repasDe(cycle.repas, jour, typeRepasId)?.variantes ?? []).filter((variante) => ids.includes(variante.recetteId));
    composition.mutate({ saisie: { jour, typeRepasId, choix: ids, variantes: servies, motif }, version: cycle.version },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.choix.titre", { repas, jour })} onFermer={onFermer}>
      <p>{t("menu.choix.explication")}</p>
      <ListeChoix choix={choix} recommandes={enregistre?.recommandes ?? []} erreur={composition.error} onChanger={setChoix} />
      <SectionVariantes choix={choix} variantes={variantes} erreur={composition.error} onChanger={setVariantes} onGabarits={setGabarits} />
      <SectionPopularite cycle={cycle} jour={jour} typeRepasId={typeRepasId} references={references} />
      <AjoutMets references={references} choix={choix} onAjouter={(ajout) => setChoix([...choix, ajout])} />
      <FormulaireMotif motifRequis={ecartes.length > 0} erreur={composition.error} enCours={composition.isPending}
        enRechargement={enRechargement} onRecharger={() => { onRecharger(); composition.reset(); }} onEnvoyer={enregistrer} />
    </ModaleDialogue>
  );
}
