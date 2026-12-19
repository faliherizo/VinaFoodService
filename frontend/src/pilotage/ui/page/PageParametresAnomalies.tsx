import { useId, useState, type SyntheticEvent } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useParametresAnomalies, useRemplacerParametresAnomalies } from "../../application/cas-utilisation/useAnomalies";
import type { BorneAnomalie, ParametresAnomalies, ReglageAnomalie } from "../../domaine/modele/Anomalie";
import { ChampAlerte } from "../composant/ChampAlerte";
import { useFormatsAlertes, type FormatsAlertes } from "../composant/useFormatsAlertes";

interface ReglageSaisi {
  readonly reglage: ReglageAnomalie;
  readonly actif: boolean;
  readonly seuil: string;
  readonly fenetre: string;
}

interface ProprietesReglage {
  readonly saisi: ReglageSaisi;
  readonly rang: number;
  readonly erreur: unknown;
  readonly formats: FormatsAlertes;
  readonly onChanger: (saisi: ReglageSaisi) => void;
}

function estReglable(borne: BorneAnomalie): boolean {
  return borne.unite !== "SANS_OBJET";
}

function Reglage({ saisi, rang, erreur, formats, onChanger }: ProprietesReglage) {
  const { t } = formats;
  const id = useId();
  const { reglage } = saisi;
  const chemin = `reglages[${String(rang)}]`;
  const bornes = (borne: BorneAnomalie) => t("pilotage.anomalies.parametres.bornes",
    { minimum: borne.minimum, maximum: borne.maximum, parDefaut: borne.parDefaut });
  return (
    <fieldset className="reglage-alerte">
      <legend>{t(`pilotage.anomalies.type.${reglage.type}`)}</legend>
      <p>{t(`pilotage.anomalies.parametres.definition.${reglage.type}`)}</p>
      <div className="case">
        <input id={id} type="checkbox" name={`${chemin}.actif`} checked={saisi.actif}
          onChange={(evenement) => { onChanger({ ...saisi, actif: evenement.currentTarget.checked }); }} />
        <label htmlFor={id}>{t("pilotage.anomalies.parametres.actif")}</label>
      </div>
      <ChampAlerte libelle={t(`pilotage.anomalies.parametres.seuil.${reglage.seuil.unite}`)} nom={`${chemin}.seuil`}
        valeur={saisi.seuil} erreur={erreur} formats={formats} aide={bornes(reglage.seuil)}
        onChanger={(seuil) => { onChanger({ ...saisi, seuil }); }} />
      {estReglable(reglage.fenetre) && (
        <ChampAlerte libelle={t(`pilotage.anomalies.parametres.fenetre.${reglage.fenetre.unite}`)} nom={`${chemin}.fenetre`}
          valeur={saisi.fenetre} erreur={erreur} formats={formats} aide={bornes(reglage.fenetre)}
          onChanger={(fenetre) => { onChanger({ ...saisi, fenetre }); }} />
      )}
    </fieldset>
  );
}

interface ProprietesFormulaire {
  readonly parametres: ParametresAnomalies;
  readonly formats: FormatsAlertes;
  /** Remplacement tenu par la page : son verdict survit au formulaire remonté à la nouvelle version. */
  readonly remplacement: ReturnType<typeof useRemplacerParametresAnomalies>;
}

function Formulaire({ parametres, formats, remplacement }: ProprietesFormulaire) {
  const { t } = formats;
  const lecture = useParametresAnomalies();
  const [reglages, setReglages] = useState<readonly ReglageSaisi[]>(parametres.reglages.map((reglage) => ({ reglage,
    actif: reglage.actif, seuil: String(reglage.seuil.valeur), fenetre: estReglable(reglage.fenetre) ? String(reglage.fenetre.valeur) : "" })));
  const erreur = remplacement.error;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ version: parametres.version, saisie: { reglages: reglages.map((saisi) =>
      ({ type: saisi.reglage.type, actif: saisi.actif, seuil: saisi.seuil, fenetre: saisi.fenetre })) } });
  };
  const conflit = erreur instanceof ErreurApi ? erreur.conflit : null;
  return (
    <form onSubmit={enregistrer} noValidate>
      <section aria-labelledby="titre-reglages-anomalies" className="reglages-alertes">
        <h2 id="titre-reglages-anomalies">{t("pilotage.anomalies.parametres.reglages")}</h2>
        {reglages.map((saisi, rang) => (
          <Reglage key={saisi.reglage.type} saisi={saisi} rang={rang} erreur={erreur} formats={formats}
            onChanger={(suivant) => { setReglages(reglages.map((courant, indice) => (indice === rang ? suivant : courant))); }} />
        ))}
      </section>
      {conflit !== null && (
        <AlerteConflitVersion conflit={conflit} enRechargement={lecture.isFetching} onRecharger={() => { void lecture.refetch(); remplacement.reset(); }} />
      )}
      {erreur !== null && conflit === null && <AlerteErreur erreur={erreur} />}
      {remplacement.isSuccess && <p role="status">{t("pilotage.anomalies.parametres.enregistres")}</p>}
      <div className="actions">
        <button type="submit" className="principal" disabled={remplacement.isPending}>{t("pilotage.anomalies.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/**
 * Seuils des anomalies (VF-39 ; EF-63, maquette 24) : activation, seuil et fenêtre de chaque contrôle de cohérence ; versionnés
 * (If-Match) et inscrits au journal de configuration. Onglet des journaux et anomalies.
 */
export function PageParametresAnomalies() {
  const formats = useFormatsAlertes();
  const { t } = formats;
  const parametres = useParametresAnomalies();
  const remplacement = useRemplacerParametresAnomalies();
  return (
    <main aria-busy={parametres.isPending}>
      <h1>{t("pilotage.anomalies.parametres.titre")}</h1>
      <p>{t("pilotage.anomalies.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && <Formulaire key={parametres.data.version} parametres={parametres.data} formats={formats} remplacement={remplacement} />}
    </main>
  );
}
