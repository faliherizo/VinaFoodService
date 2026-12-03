import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useComplementsAide, useRetirerComplementAide } from "../../application/cas-utilisation/useAide";
import type { ComplementAide } from "../../domaine/modele/Aide";
import { ModaleComplementAide } from "../modale/ModaleComplementAide";

/** Confirmation du retrait d'un complément : l'aide de l'éditeur reste. */
function ModaleRetrait({ cle, titre, onFermer }: { readonly cle: string; readonly titre: string; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const retrait = useRetirerComplementAide();
  return (
    <ModaleDialogue titre={t("aide.ui.tenant.retirer", { titre })} onFermer={onFermer}>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      <p>{t("aide.ui.tenant.confirmerRetrait")}</p>
      <div className="actions">
        <button type="button" className="principal" disabled={retrait.isPending}
          onClick={() => { retrait.mutate(cle, { onSuccess: onFermer }); }}>{t("aide.ui.tenant.confirmer")}</button>
        <button type="button" onClick={onFermer}>{t("aide.ui.tenant.annuler")}</button>
      </div>
    </ModaleDialogue>
  );
}

/** Compléments du tenant : écran (ou « inconnu » s'il n'existe plus, règle 5), nombre de blocs, modification et retrait. */
function TableauComplements({ complements, cles, onModifier, onRetirer }: { readonly complements: readonly ComplementAide[];
  readonly cles: readonly string[]; readonly onModifier: (complement: ComplementAide) => void;
  readonly onRetirer: (complement: ComplementAide) => void }) {
  const { t } = useTranslation();
  const titre = (cle: string) => (cles.includes(cle) ? t(`aide.${cle}.titre`) : `${cle} — ${t("aide.ui.tenant.orphelin")}`);
  return (
    <table>
      <caption>{t("aide.ui.tenant.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("aide.ui.tenant.ecran")}</th>
          <th scope="col">{t("aide.ui.tenant.blocs")}</th>
          <th scope="col">{t("aide.ui.tenant.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {complements.map((complement) => (
          <tr key={complement.cle}>
            <th scope="row">{titre(complement.cle)}</th>
            <td>{Object.values(complement.blocs).reduce((total, blocs) => total + blocs.length, 0)}</td>
            <td>
              <button type="button" onClick={() => { onModifier(complement); }}>{t("aide.ui.tenant.modifier", { titre: titre(complement.cle) })}</button>
              <button type="button" onClick={() => { onRetirer(complement); }}>{t("aide.ui.tenant.retirer", { titre: titre(complement.cle) })}</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Modale ouverte : nouveau complément (écrans sans complément seulement : rien n'est remplacé à l'insu), modification, ou retrait. */
function Modales({ edite, retire, cles, existants, onFermer }: { readonly edite: ComplementAide | "nouveau" | null;
  readonly retire: ComplementAide | null; readonly cles: readonly string[]; readonly existants: readonly ComplementAide[];
  readonly onFermer: () => void }) {
  const { t } = useTranslation();
  if (edite === "nouveau") {
    return <ModaleComplementAide cles={cles.filter((cle) => !existants.some((complement) => complement.cle === cle))} onFermer={onFermer} />;
  }
  if (edite !== null) return <ModaleComplementAide complement={edite} cles={cles} onFermer={onFermer} />;
  if (retire === null) return null;
  return <ModaleRetrait cle={retire.cle} titre={cles.includes(retire.cle) ? t(`aide.${retire.cle}.titre`) : retire.cle} onFermer={onFermer} />;
}

/** Aides de l'organisation (MT-11, règles 4 à 6, UI-66) : compléments ajoutés à l'aide de l'éditeur, écran par écran. */
export function PageAidesTenant({ cles }: { readonly cles: readonly string[] }) {
  const { t } = useTranslation();
  const complements = useComplementsAide();
  const [edite, setEdite] = useState<ComplementAide | "nouveau" | null>(null);
  const [retire, setRetire] = useState<ComplementAide | null>(null);
  return (
    <main>
      <h1>{t("aide.ui.tenant.titre")}</h1>
      <p>{t("aide.ui.tenant.explication")}</p>
      <div className="actions">
        <button type="button" onClick={() => { setEdite("nouveau"); }}>{t("aide.ui.tenant.nouveau")}</button>
      </div>
      {complements.isPending && <p role="status">{t("commun.chargement")}</p>}
      {complements.isError && <AlerteErreur erreur={complements.error} />}
      {complements.data?.length === 0 && <p>{t("aide.ui.tenant.aucun")}</p>}
      {complements.data !== undefined && complements.data.length > 0 && (
        <TableauComplements complements={complements.data} cles={cles} onModifier={setEdite} onRetirer={setRetire} />
      )}
      <Modales edite={edite} retire={retire} cles={cles} existants={complements.data ?? []} onFermer={() => { setEdite(null); setRetire(null); }} />
    </main>
  );
}
