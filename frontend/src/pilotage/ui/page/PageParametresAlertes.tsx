import { useId, useState, type SyntheticEvent } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAlertes, useParametresAlertes, useRemplacerParametresAlertes } from "../../application/cas-utilisation/useAlertes";
import type { ParametresAlertes, ReglageAlerte } from "../../domaine/modele/Alerte";
import { sansFiltre } from "../../domaine/regle/alertes";
import { ChampAlerte } from "../composant/ChampAlerte";
import { SectionAbonnementsRoles } from "../composant/SectionAbonnementsRoles";
import { SectionPlafondCourriels } from "../composant/SectionPlafondCourriels";
import { NiveauxCritiques, type NiveauSaisi } from "../composant/NiveauxCritiques";
import { useFormatsAlertes, type FormatsAlertes } from "../composant/useFormatsAlertes";

interface ReglageSaisi {
  readonly reglage: ReglageAlerte;
  readonly actif: boolean;
  readonly seuil: string;
}

interface ProprietesReglage {
  readonly saisi: ReglageSaisi;
  readonly rang: number;
  readonly erreur: unknown;
  readonly formats: FormatsAlertes;
  readonly onChanger: (saisi: ReglageSaisi) => void;
}

function Reglage({ saisi, rang, erreur, formats, onChanger }: ProprietesReglage) {
  const { t } = formats;
  const id = useId();
  const { reglage } = saisi;
  return (
    <fieldset className="reglage-alerte">
      <legend>{t(`pilotage.alertes.type.${reglage.type}`)}</legend>
      <p>{t(`pilotage.alertes.parametres.definition.${reglage.type}`)}</p>
      <div className="case">
        <input id={id} type="checkbox" name={`reglages[${String(rang)}].actif`} checked={saisi.actif}
          onChange={(evenement) => { onChanger({ ...saisi, actif: evenement.currentTarget.checked }); }} />
        <label htmlFor={id}>{t("pilotage.alertes.parametres.actif")}</label>
      </div>
      <ChampAlerte libelle={t(`pilotage.alertes.parametres.seuil.${reglage.unite}`)} nom={`reglages[${String(rang)}].seuil`}
        valeur={saisi.seuil} erreur={erreur} formats={formats} onChanger={(seuil) => { onChanger({ ...saisi, seuil }); }}
        aide={t("pilotage.alertes.parametres.bornes", { minimum: reglage.minimum, maximum: reglage.maximum, parDefaut: reglage.parDefaut })} />
    </fieldset>
  );
}

interface ProprietesFormulaire {
  readonly parametres: ParametresAlertes;
  readonly formats: FormatsAlertes;
  /** Remplacement tenu par la page : son verdict survit au formulaire remonté à la nouvelle version. */
  readonly remplacement: ReturnType<typeof useRemplacerParametresAlertes>;
}

function Formulaire({ parametres, formats, remplacement }: ProprietesFormulaire) {
  const { t } = formats;
  const lecture = useParametresAlertes();
  const sites = useAlertes(sansFiltre(), 1, 1).data?.sites ?? [];
  const [reglages, setReglages] = useState<readonly ReglageSaisi[]>(parametres.reglages.map((reglage) =>
    ({ reglage, actif: reglage.actif, seuil: String(reglage.seuil) })));
  const [niveaux, setNiveaux] = useState<readonly NiveauSaisi[]>(parametres.niveaux.map((niveau) =>
    ({ denreeId: niveau.denreeId, nom: niveau.nomDenree ?? "", siteId: niveau.siteId ?? "", quantite: String(niveau.quantite) })));
  const erreur = remplacement.error;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    remplacement.mutate({ version: parametres.version, saisie: {
      reglages: reglages.map((saisi) => ({ type: saisi.reglage.type, actif: saisi.actif, seuil: saisi.seuil })),
      niveaux: niveaux.map((niveau) => ({ denreeId: niveau.denreeId, siteId: niveau.siteId === "" ? null : niveau.siteId, quantite: niveau.quantite })),
    } });
  };
  const conflit = erreur instanceof ErreurApi ? erreur.conflit : null;
  return (
    <form onSubmit={enregistrer} noValidate>
      <section aria-labelledby="titre-reglages-alertes" className="reglages-alertes">
        <h2 id="titre-reglages-alertes">{t("pilotage.alertes.parametres.reglages")}</h2>
        {reglages.map((saisi, rang) => (
          <Reglage key={saisi.reglage.type} saisi={saisi} rang={rang} erreur={erreur} formats={formats}
            onChanger={(suivant) => { setReglages(reglages.map((courant, indice) => (indice === rang ? suivant : courant))); }} />
        ))}
      </section>
      <NiveauxCritiques niveaux={niveaux} sites={sites} erreur={erreur} formats={formats} onChanger={setNiveaux} />
      {conflit !== null && (
        <AlerteConflitVersion conflit={conflit} enRechargement={lecture.isFetching} onRecharger={() => { void lecture.refetch(); remplacement.reset(); }} />
      )}
      {erreur !== null && conflit === null && <AlerteErreur erreur={erreur} />}
      {remplacement.isSuccess && <p role="status">{t("pilotage.alertes.parametres.enregistres")}</p>}
      <div className="actions">
        <button type="submit" className="principal" disabled={remplacement.isPending}>{t("pilotage.alertes.parametres.enregistrer")}</button>
      </div>
    </form>
  );
}

/**
 * Seuils des alertes (VF-14 ; EF-47, maquette 23) : activation et seuil de chaque type, niveaux critiques par denrée et par site ;
 * versionnés (If-Match) et inscrits au journal de configuration ; abonnements des rôles aux alertes (VF-50).
 */
export function PageParametresAlertes() {
  const formats = useFormatsAlertes();
  const { t } = formats;
  const parametres = useParametresAlertes();
  const remplacement = useRemplacerParametresAlertes();
  return (
    <main aria-busy={parametres.isPending}>
      <h1>{t("pilotage.alertes.parametres.titre")}</h1>
      <p>{t("pilotage.alertes.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && <Formulaire key={parametres.data.version} parametres={parametres.data} formats={formats} remplacement={remplacement} />}
      <SectionAbonnementsRoles formats={formats} />
      <SectionPlafondCourriels formats={formats} />
    </main>
  );
}
