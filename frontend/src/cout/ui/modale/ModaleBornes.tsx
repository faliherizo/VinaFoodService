import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useBornes, useRemplacerBornes } from "../../application/cas-utilisation/useCouts";
import type { Bornes, Reference } from "../../domaine/modele/Cout";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly typesPlat: readonly Reference[];
  readonly onFermer: () => void;
}

const CHAMPS = ["borneBasse", "borneHaute"] as const;

/** Montant enregistré, tel qu'on le saisit (« 0,70 ») ; vide pour un type jamais borné. */
function saisieDe(valeur: number | undefined, langue: string): string {
  return valeur === undefined ? "" : new Intl.NumberFormat(langue, { minimumFractionDigits: 2, useGrouping: false }).format(valeur);
}

/** Erreur à annoncer hors des champs : refus d'accès, panne ; un conflit de version a son propre message. */
function ErreurGenerale({ erreur, onRecharger, enRechargement }: { readonly erreur: Error; readonly onRecharger: () => void;
  readonly enRechargement: boolean }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  if (erreur instanceof ErreurApi && CHAMPS.some((champ) => erreur.erreurDuChamp(champ) !== undefined)) return null;
  return <AlerteErreur erreur={erreur} />;
}

/** Type de plat choisi ; sans choix explicite, le premier type reçu (les types peuvent arriver après l'ouverture). */
function useTypeChoisi(typesPlat: readonly Reference[]): readonly [string, (id: string) => void] {
  const [choix, setChoix] = useState("");
  return [choix !== "" ? choix : (typesPlat[0]?.id ?? ""), setChoix] as const;
}

/** Bornes enregistrées du type, à corriger ; vides pour un type jamais borné. */
function ChampsBornes({ courantes, erreur }: { readonly courantes: Bornes | undefined; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <ChampFormulaire libelle={t("cout.bornes.basse")} nom="borneBasse" aide={t("cout.bornes.aide")} erreur={erreur}
        valeurInitiale={saisieDe(courantes?.borneBasse, i18n.language)} />
      <ChampFormulaire libelle={t("cout.bornes.haute")} nom="borneHaute" aide={t("cout.bornes.aide")} erreur={erreur}
        valeurInitiale={saisieDe(courantes?.borneHaute, i18n.language)} />
    </>
  );
}

/** Bornes du coût par portion d'un type de plat (EF-12, `cout.ecrire`) : 0,01 ≤ basse < haute ≤ 10 000 dans la devise de tenue, au cent. */
export function ModaleBornes({ typesPlat, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const bornes = useBornes();
  const remplacement = useRemplacerBornes();
  const [typePlatId, choisir] = useTypeChoisi(typesPlat);
  const courantes = bornes.data?.find((borne) => borne.typePlatId === typePlatId);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    remplacement.mutate({ typePlatId, version: courantes?.version ?? 0,
      saisie: { borneBasse: valeurDuChamp(formulaire, "borneBasse"), borneHaute: valeurDuChamp(formulaire, "borneHaute") } },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("cout.bornes.titre")} onFermer={onFermer}>
      <form onSubmit={enregistrer} noValidate>
        <div className="champ">
          <label htmlFor={`${id}-type`}>{t("cout.bornes.typePlat")}</label>
          <select id={`${id}-type`} value={typePlatId} onChange={(evenement) => { choisir(evenement.currentTarget.value); remplacement.reset(); }}>
            {typesPlat.map((type) => <option key={type.id} value={type.id}>{libelleReference(typesPlat, type.id, i18n.language)}</option>)}
          </select>
        </div>
        <ChampsBornes key={`${typePlatId}-${String(courantes?.version ?? 0)}`} courantes={courantes} erreur={remplacement.error} />
        {remplacement.error !== null && (
          <ErreurGenerale erreur={remplacement.error} enRechargement={bornes.isFetching}
            onRecharger={() => { void bornes.refetch(); remplacement.reset(); }} />
        )}
        <div className="actions">
          <button type="submit" disabled={remplacement.isPending || typePlatId === ""}>{t("cout.bornes.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
