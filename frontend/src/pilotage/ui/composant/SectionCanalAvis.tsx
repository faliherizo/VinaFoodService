import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCanalAvis, useChoisirCanalAvis } from "../../application/cas-utilisation/useCanalAvis";
import type { CanalAvis, LangueAvis } from "../../domaine/modele/Alerte";
import { erreurChoix, LANGUES_AVIS, langueAvis } from "../../domaine/regle/canalAvis";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface ProprietesCanal {
  readonly canal: CanalAvis;
  readonly formats: FormatsAlertes;
  readonly choix: ReturnType<typeof useChoisirCanalAvis>;
}

/** Courriel consenti : état, plafond et retrait d'un geste (Loi 25 : retrait aussi simple que le consentement). */
function Consenti({ canal, formats, choix }: ProprietesCanal) {
  const { t, horodatage } = formats;
  return (
    <>
      <p>{t("pilotage.alertes.courriel.actif", { langue: t(`pilotage.alertes.courriel.langues.${canal.langue}`),
        date: horodatage(canal.consentiLe ?? "") })}</p>
      <div className="actions">
        <button type="button" disabled={choix.isPending}
          onClick={() => { choix.mutate({ courriel: false, consentement: false, langue: canal.langue }); }}>
          {t("pilotage.alertes.courriel.retirer")}
        </button>
      </div>
    </>
  );
}

/** Consentement explicite : case non cochée par défaut, finalité liée à la case, langue du courriel. */
function Consentement({ canal, formats, choix }: ProprietesCanal) {
  const { t, horodatage } = formats;
  const { i18n } = useTranslation();
  const id = useId();
  const [consentement, setConsentement] = useState(false);
  const [langue, setLangue] = useState<LangueAvis>(langueAvis(i18n.language));
  const [erreur, setErreur] = useState<string | null>(null);
  const activer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisie = { courriel: true, consentement, langue };
    const refus = erreurChoix(saisie);
    setErreur(refus);
    if (refus === null) choix.mutate(saisie);
  };
  const decrite = [`${id}-finalite`, erreur === null ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <form onSubmit={activer} noValidate>
      <p>{t("pilotage.alertes.courriel.inactif")}</p>
      {canal.retireLe !== null && <p>{t("pilotage.alertes.courriel.retire", { date: horodatage(canal.retireLe) })}</p>}
      <p id={`${id}-finalite`}>{t("pilotage.alertes.courriel.finalite")}</p>
      <div className="case">
        <input id={`${id}-consentement`} type="checkbox" name="consentement" checked={consentement} aria-invalid={erreur !== null}
          aria-describedby={decrite}
          onChange={(evenement) => { setConsentement(evenement.currentTarget.checked); setErreur(null); }} />
        <label htmlFor={`${id}-consentement`}>{t("pilotage.alertes.courriel.consentement")}</label>
      </div>
      {erreur !== null && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${erreur}`)}</p>}
      <div className="champ">
        <label htmlFor={`${id}-langue`}>{t("pilotage.alertes.courriel.langue")}</label>
        <select id={`${id}-langue`} name="langue" value={langue}
          onChange={(evenement) => { setLangue(langueAvis(evenement.currentTarget.value)); }}>
          {LANGUES_AVIS.map((choisie) => <option key={choisie} value={choisie}>{t(`pilotage.alertes.courriel.langues.${choisie}`)}</option>)}
        </select>
      </div>
      <div className="actions">
        <button type="submit" className="principal" disabled={choix.isPending}>{t("pilotage.alertes.courriel.activer")}</button>
      </div>
    </form>
  );
}

function Canal({ canal, formats, choix }: ProprietesCanal) {
  const { t } = formats;
  if (canal.adresse === null) return <p>{t("pilotage.alertes.courriel.sansAdresse")}</p>;
  return (
    <>
      <p>{t("pilotage.alertes.courriel.adresse", { adresse: canal.adresse })}</p>
      <p>{t("pilotage.alertes.courriel.plafond", { count: canal.plafondQuotidien })}</p>
      {canal.courriel ? <Consenti canal={canal} formats={formats} choix={choix} />
        : <Consentement canal={canal} formats={formats} choix={choix} />}
    </>
  );
}

/**
 * Canal de mes avis (VF-59, ADR 0186) : les avis restent dans l'application ; un résumé par courriel, à l'adresse nominative de mon
 * compte, sur consentement explicite et révocable.
 */
export function SectionCanalAvis({ formats }: { readonly formats: FormatsAlertes }) {
  const { t } = formats;
  const lecture = useCanalAvis();
  const choix = useChoisirCanalAvis();
  const annonce = choix.isSuccess ? t(choix.variables.courriel ? "pilotage.alertes.courriel.active" : "pilotage.alertes.courriel.retiree") : "";
  return (
    <section aria-labelledby="titre-canal-avis" aria-busy={lecture.isPending} className="reglages-alertes">
      <h2 id="titre-canal-avis">{t("pilotage.alertes.courriel.titre")}</h2>
      <p>{t("pilotage.alertes.courriel.explication")}</p>
      {lecture.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {choix.isError && <AlerteErreur erreur={choix.error} />}
      <p role="status" aria-live="polite">{annonce}</p>
      {lecture.data !== undefined && <Canal canal={lecture.data} formats={formats} choix={choix} />}
    </section>
  );
}
