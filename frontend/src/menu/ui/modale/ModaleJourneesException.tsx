import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCycle, usePrevoirException, useRetirerException } from "../../application/cas-utilisation/useCycles";
import { useJourneesThematiques } from "../../application/cas-utilisation/useReferencesMenu";
import { estModifiable, type Cycle, type CycleResume, type JourneeThematique } from "../../domaine/modele/Cycle";
import { joursDuCycle, libelleJournee } from "../../domaine/regle/calendrier";

interface Proprietes {
  readonly cycle: CycleResume;
  /** `menu.ecrire` : prévoir et retirer proposés (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
  readonly onFermer: () => void;
}

interface ProprietesListe {
  readonly cycle: Cycle;
  readonly journees: readonly JourneeThematique[];
  readonly peutRetirer: boolean;
}

function ListeExceptions({ cycle, journees, peutRetirer }: ProprietesListe) {
  const { t, i18n } = useTranslation();
  const retrait = useRetirerException(cycle.id);
  if (cycle.exceptions.length === 0) return <p>{t("menu.exceptions.aucune")}</p>;
  return (
    <>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      <ul aria-label={t("menu.exceptions.liste")}>
        {cycle.exceptions.map((exception) => (
          <li key={exception.jour}>
            <div className="actions">
              <span>{t("menu.exceptions.element", { jour: exception.jour,
                journee: libelleJournee(journees, exception.journeeThematiqueId, i18n.language) })}</span>
              {peutRetirer && (
                <button type="button" disabled={retrait.isPending} onClick={() => retrait.mutate(exception.jour)}>
                  {t("menu.exceptions.retirer", { jour: exception.jour })}
                </button>
              )}
            </div>
          </li>
        ))}
      </ul>
    </>
  );
}

function FormulaireException({ cycle, journees }: Omit<ProprietesListe, "peutRetirer">) {
  const { t, i18n } = useTranslation();
  const prevision = usePrevoirException(cycle.id);
  const enVigueur = journees.filter((journee) => journee.estEnVigueur);
  if (enVigueur.length === 0) return <p>{t("menu.exceptions.aucunCatalogue")}</p>;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    prevision.mutate({ jour: valeurDuChamp(donnees, "jour"), journeeThematiqueId: valeurDuChamp(donnees, "journeeThematiqueId") });
  };
  return (
    <form onSubmit={soumettre} noValidate>
      {prevision.isError && <AlerteErreur erreur={prevision.error} />}
      <ChampSelection libelle={t("menu.exceptions.jour")} aide={t("menu.exceptions.aideJour")} nom="jour" erreur={prevision.error}
        options={joursDuCycle(cycle.dureeJours).map((jour) => ({ valeur: String(jour), libelle: t("menu.exceptions.jourN", { jour }) }))} />
      <ChampSelection libelle={t("menu.exceptions.journee")} nom="journeeThematiqueId" erreur={prevision.error}
        options={enVigueur.map((journee) => ({ valeur: journee.id, libelle: libelleTraduit(journee.libelles, i18n.language, journee.code) }))} />
      <button type="submit" disabled={prevision.isPending}>{t("menu.exceptions.prevoir")}</button>
    </form>
  );
}

/** Journées d'exception du cycle (VF-07b, CA-9, EF-19) : liste, ajout ou remplacement, retrait ; seulement sur un brouillon. */
export function ModaleJourneesException({ cycle, peutEcrire, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const lu = useCycle(cycle.id);
  const journees = useJourneesThematiques().data ?? [];
  const modifiable = peutEcrire && estModifiable(cycle);
  return (
    <ModaleDialogue titre={t("menu.exceptions.titre", { nom: cycle.nom })} onFermer={onFermer}>
      <p>{t("menu.exceptions.explication")}</p>
      {lu.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lu.isError && <AlerteErreur erreur={lu.error} />}
      {lu.data !== undefined && <ListeExceptions cycle={lu.data} journees={journees} peutRetirer={modifiable} />}
      {peutEcrire && !estModifiable(cycle) && <p>{t("menu.exceptions.nonModifiable")}</p>}
      {modifiable && lu.data !== undefined && <FormulaireException cycle={lu.data} journees={journees} />}
    </ModaleDialogue>
  );
}
