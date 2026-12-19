import { useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { useMets } from "../../application/cas-utilisation/useComposition";
import {
  MODES_VARIATION, NATURES_VARIATION, type ContingentSimule, type DenreeSimulee, type ModeVariation, type NatureVariation, type SaisieVariation,
} from "../../domaine/modele/Simulation";
import { VARIATIONS_MAXIMUM, changerMode, changerNature, variationVierge } from "../../domaine/regle/simulation";
import { ChampControle } from "./ChampControle";

type Traduction = ReturnType<typeof useTranslation>["t"];

interface MetsNomme {
  readonly id: string;
  readonly nom: string;
}

interface ProprietesListe {
  readonly libelle: string;
  readonly chemin: string;
  readonly valeur: string;
  readonly options: readonly MetsNomme[];
  readonly vide: string;
  readonly erreur: unknown;
  readonly t: Traduction;
  readonly onChanger: (valeur: string) => void;
}

function ListeChoix({ libelle, chemin, valeur, options, vide, erreur, t, onChanger }: ProprietesListe) {
  return (
    <ChampControle libelle={libelle} chemin={chemin} erreur={erreur} t={t}>
      {(id, description, invalide) => (
        <select id={id} value={valeur} aria-invalid={invalide} aria-describedby={description}
          onChange={(evenement) => onChanger(evenement.currentTarget.value)}>
          <option value="">{vide}</option>
          {options.map((option) => <option key={option.id} value={option.id}>{option.nom}</option>)}
        </select>
      )}
    </ChampControle>
  );
}

interface ProprietesNombre {
  readonly libelle: string;
  readonly chemin: string;
  readonly valeur: string;
  readonly aide: string;
  readonly erreur: unknown;
  readonly t: Traduction;
  readonly onChanger: (valeur: string) => void;
}

function ChampNombre({ libelle, chemin, valeur, aide, erreur, t, onChanger }: ProprietesNombre) {
  return (
    <ChampControle libelle={libelle} chemin={chemin} erreur={erreur} t={t} aide={aide}>
      {(id, description, invalide) => (
        <input id={id} type="number" inputMode="decimal" value={valeur} aria-invalid={invalide} aria-describedby={description}
          onChange={(evenement) => onChanger(evenement.currentTarget.value)} />
      )}
    </ChampControle>
  );
}

interface ProprietesPropose {
  readonly rang: number;
  readonly valeur: string;
  readonly erreur: unknown;
  readonly onChanger: (valeur: string) => void;
}

/** Mets proposé : une page du bottin à la fois (« Autres mets du bottin »), le mets choisi restant offert d'une page à l'autre. */
function ChoixMetsPropose({ rang, valeur, erreur, onChanger }: ProprietesPropose) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [choisi, setChoisi] = useState<MetsNomme | null>(null);
  const mets = useMets("", page);
  const offerts = (mets.data?.elements ?? []).map((choix) => ({ id: choix.id, nom: choix.nom }));
  const options = choisi === null || offerts.some((choix) => choix.id === choisi.id) ? offerts : [choisi, ...offerts];
  const choisir = (id: string) => {
    setChoisi(offerts.find((choix) => choix.id === id) ?? null);
    onChanger(id);
  };
  const totalPages = mets.data?.totalPages ?? 1;
  return (
    <div className="choix-mets-propose">
      <ListeChoix libelle={t("menu.simulation.variation.propose")} chemin={`variations[${String(rang)}].proposeId`} valeur={valeur}
        options={options} vide={t("menu.simulation.variation.choisirMets")} erreur={erreur} t={t} onChanger={choisir} />
      {totalPages > 1 && (
        <button type="button" onClick={() => setPage(page >= totalPages ? 1 : page + 1)}>
          {t("menu.simulation.variation.autresMets", { page: page >= totalPages ? 1 : page + 1, total: totalPages })}
        </button>
      )}
    </div>
  );
}

interface ProprietesVariation {
  readonly rang: number;
  readonly variation: SaisieVariation;
  readonly metsCycle: readonly MetsNomme[];
  readonly denrees: readonly DenreeSimulee[];
  readonly contingents: readonly ContingentSimule[];
  readonly erreur: unknown;
  readonly onChanger: (variation: SaisieVariation) => void;
  readonly onRetirer: () => void;
}

type ProprietesNature = Omit<ProprietesVariation, "onRetirer">;

/** Outils communs aux champs d'une nature : chemin d'erreur de l'API et changement d'un champ. */
function outils({ rang, variation, onChanger }: ProprietesNature) {
  return {
    chemin: (champ: string) => `variations[${String(rang)}].${champ}`,
    changer: (champ: keyof SaisieVariation) => (valeur: string) => onChanger({ ...variation, [champ]: valeur }),
  };
}

function ChampsPresences(proprietes: ProprietesNature) {
  const { variation, contingents, erreur, onChanger } = proprietes;
  const { t } = useTranslation();
  const { chemin, changer } = outils(proprietes);
  return (
    <>
      <ListeChoix libelle={t("menu.simulation.variation.contingent")} chemin={chemin("contingentId")} valeur={variation.contingentId}
        options={contingents} vide={t(contingents.length === 0 ? "menu.simulation.variation.toutLeSiteSimulerDAbord"
          : "menu.simulation.variation.toutLeSite")} erreur={erreur} t={t} onChanger={changer("contingentId")} />
      <ChampControle libelle={t("menu.simulation.variation.mode")} chemin={chemin("mode")} erreur={erreur} t={t}>
        {(id, description, invalide) => (
          <select id={id} value={variation.mode} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => onChanger(changerMode(variation, evenement.currentTarget.value as ModeVariation))}>
            {MODES_VARIATION.map((mode) => <option key={mode} value={mode}>{t(`menu.simulation.mode.${mode}`)}</option>)}
          </select>
        )}
      </ChampControle>
      <ChampNombre libelle={t("menu.simulation.variation.presences")} chemin={chemin("valeur")} valeur={variation.valeur}
        aide={t(`menu.simulation.variation.aidePresences.${variation.mode}`)} erreur={erreur} t={t} onChanger={changer("valeur")} />
    </>
  );
}

function ChampsRemplacement(proprietes: ProprietesNature) {
  const { rang, variation, metsCycle, erreur } = proprietes;
  const { t } = useTranslation();
  const { chemin, changer } = outils(proprietes);
  return (
    <>
      <ListeChoix libelle={t("menu.simulation.variation.remplace")} chemin={chemin("remplaceId")} valeur={variation.remplaceId}
        options={metsCycle} vide={t("menu.simulation.variation.choisirMets")} erreur={erreur} t={t} onChanger={changer("remplaceId")} />
      <ChoixMetsPropose rang={rang} valeur={variation.proposeId} erreur={erreur} onChanger={changer("proposeId")} />
    </>
  );
}

function ChampsPrix(proprietes: ProprietesNature) {
  const { variation, denrees, erreur } = proprietes;
  const { t } = useTranslation();
  const { chemin, changer } = outils(proprietes);
  return (
    <>
      <ListeChoix libelle={t("menu.simulation.variation.denree")} chemin={chemin("denreeId")} valeur={variation.denreeId}
        options={denrees.map((denree) => ({ id: denree.denreeId, nom: denree.nom ?? t("menu.simulation.denreeSansNom") }))}
        vide={t(denrees.length === 0 ? "menu.simulation.variation.simulerDAbord" : "menu.simulation.variation.choisirDenree")}
        erreur={erreur} t={t} onChanger={changer("denreeId")} />
      <ChampNombre libelle={t("menu.simulation.variation.prix")} chemin={chemin("valeur")} valeur={variation.valeur}
        aide={t("menu.simulation.variation.aidePrix")} erreur={erreur} t={t} onChanger={changer("valeur")} />
    </>
  );
}

function ChampsPart(proprietes: ProprietesNature) {
  const { variation, metsCycle, erreur } = proprietes;
  const { t } = useTranslation();
  const { chemin, changer } = outils(proprietes);
  return (
    <>
      <ListeChoix libelle={t("menu.simulation.variation.mets")} chemin={chemin("metsId")} valeur={variation.metsId} options={metsCycle}
        vide={t("menu.simulation.variation.choisirMets")} erreur={erreur} t={t} onChanger={changer("metsId")} />
      <ChampNombre libelle={t("menu.simulation.variation.part")} chemin={chemin("valeur")} valeur={variation.valeur}
        aide={t("menu.simulation.variation.aidePart")} erreur={erreur} t={t} onChanger={changer("valeur")} />
    </>
  );
}

/** Champs propres à chaque nature de variation : une nouvelle nature s'ajoute ici, sans toucher aux autres. */
const CHAMPS_NATURE: Readonly<Record<NatureVariation, (proprietes: ProprietesNature) => ReactNode>> = {
  presences: ChampsPresences, remplacement: ChampsRemplacement, prix: ChampsPrix, part: ChampsPart,
};

function ChampsNature(proprietes: ProprietesNature) {
  const Champs = CHAMPS_NATURE[proprietes.variation.nature];
  return <Champs {...proprietes} />;
}

function EditeurVariation(proprietes: ProprietesVariation) {
  const { t } = useTranslation();
  const { rang, variation, erreur, onChanger, onRetirer } = proprietes;
  const numero = rang + 1;
  return (
    <fieldset className="variation-simulee">
      <legend>{t("menu.simulation.variation.titre", { numero })}</legend>
      <ChampControle libelle={t("menu.simulation.variation.nature")} chemin={`variations[${String(rang)}].nature`} erreur={erreur} t={t}>
        {(id, description, invalide) => (
          <select id={id} value={variation.nature} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => onChanger(changerNature(variation, evenement.currentTarget.value as NatureVariation))}>
            {NATURES_VARIATION.map((nature) => <option key={nature} value={nature}>{t(`menu.simulation.nature.${nature}`)}</option>)}
          </select>
        )}
      </ChampControle>
      <ChampsNature {...proprietes} />
      <div className="actions">
        <button type="button" onClick={onRetirer}>{t("menu.simulation.variation.retirer", { numero })}</button>
      </div>
    </fieldset>
  );
}

interface Proprietes {
  readonly variations: readonly SaisieVariation[];
  readonly metsCycle: readonly MetsNomme[];
  /** Denrées de la dernière simulation : celles dont on peut faire varier le prix. */
  readonly denrees: readonly DenreeSimulee[];
  /** Contingents de la dernière simulation : ceux dont on peut faire varier les seules présences (VF-42). */
  readonly contingents: readonly ContingentSimule[];
  readonly erreur: unknown;
  readonly onChanger: (variations: readonly SaisieVariation[]) => void;
}

/**
 * Variations d'un scénario, appliquées dans l'ordre (ADR 0151) : présences, remplacement d'un mets, prix d'une denrée, part d'un
 * mets ; au plus dix. Chaque erreur de l'API s'écrit sous son champ.
 */
export function EditeurVariations({ variations, metsCycle, denrees, contingents, erreur, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const [compteur, setCompteur] = useState(variations.length);
  const ajouter = () => {
    setCompteur(compteur + 1);
    onChanger([...variations, variationVierge(`variation-${String(compteur + 1)}`, "presences")]);
  };
  return (
    <div className="variations-simulees">
      {variations.length === 0 && <p>{t("menu.simulation.variation.aucune")}</p>}
      {variations.map((variation, rang) => (
        <EditeurVariation key={variation.cle} rang={rang} variation={variation} metsCycle={metsCycle} denrees={denrees}
          contingents={contingents} erreur={erreur}
          onChanger={(changee) => onChanger(variations.map((autre) => (autre.cle === changee.cle ? changee : autre)))}
          onRetirer={() => onChanger(variations.filter((autre) => autre.cle !== variation.cle))} />
      ))}
      <div className="actions">
        <button type="button" disabled={variations.length >= VARIATIONS_MAXIMUM} onClick={ajouter}>
          {t("menu.simulation.variation.ajouter")}
        </button>
      </div>
    </div>
  );
}
