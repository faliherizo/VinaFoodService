import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useApprouverBudget, useBudget } from "../../application/cas-utilisation/useBudgets";
import type { DetailBudget } from "../../domaine/modele/Budgets";
import { useFormatDevise } from "../composant/useFormatsControle";
import type { BudgetARevoir } from "./ModaleSaisieBudget";

interface Proprietes {
  readonly budgetId: string;
  readonly titre: string;
  readonly peutSaisir: boolean;
  readonly peutApprouver: boolean;
  readonly onReviser: (budget: BudgetARevoir) => void;
  readonly onApprouve: (message: string) => void;
  readonly onFermer: () => void;
}

/** Montants mensuels de la révision courante, et ceux de la révision approuvée qui fait foi pour la consommation. */
function Montants({ detail }: { readonly detail: DetailBudget }) {
  const { t, i18n } = useTranslation();
  const devise = useFormatDevise();
  const mois = new Intl.DateTimeFormat(i18n.language, { month: "long", timeZone: "UTC" });
  const { budget } = detail;
  return (
    <table className="tableau-controle">
      <caption>{t("budgets.detail.montants")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("budgets.detail.colonne.mois")}</th>
          <th scope="col">{t("budgets.detail.colonne.courante", { revision: budget.revision })}</th>
          {detail.montantsApprouves !== null && <th scope="col">{t("budgets.detail.colonne.approuvee", { revision: budget.revisionApprouvee })}</th>}
        </tr>
      </thead>
      <tbody>
        {detail.montants.map((montant, rang) => {
          const nom = mois.format(new Date(Date.UTC(budget.exercice, rang, 1)));
          const approuve = detail.montantsApprouves?.[rang] ?? null;
          return (
            <tr key={nom}>
              <th scope="row" data-libelle={t("budgets.detail.colonne.mois")}>{nom}</th>
              <td data-libelle={t("budgets.detail.colonne.courante", { revision: budget.revision })} className="montant">{devise(montant, budget.devise)}</td>
              {approuve !== null && (
                <td data-libelle={t("budgets.detail.colonne.approuvee", { revision: budget.revisionApprouvee })} className="montant">
                  {devise(approuve, budget.devise)}</td>
              )}
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}

/** Révisions, la plus récente d'abord : qui l'a saisie, et qui l'a approuvée. */
function Revisions({ detail }: { readonly detail: DetailBudget }) {
  const { t, i18n } = useTranslation();
  const devise = useFormatDevise();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeStyle: "short" });
  return (
    <>
      <h3>{t("budgets.detail.revisions")}</h3>
      <ul className="actes-demande">
        {detail.revisions.map((revision) => (
          <li key={revision.numero}>
            {t("budgets.detail.revision", { numero: revision.numero, montant: devise(revision.montantAnnuel, detail.budget.devise),
              par: revision.saisiePar, le: moment.format(new Date(revision.saisieLe)) })}
            {revision.approuveePar !== null && revision.approuveeLe !== null
              && ` ${t("budgets.detail.approbation", { par: revision.approuveePar, le: moment.format(new Date(revision.approuveeLe)) })}`}
          </li>
        ))}
      </ul>
    </>
  );
}

function Contenu({ detail, droits, onReviser, onApprouve }: { readonly detail: DetailBudget;
  readonly droits: { readonly peutSaisir: boolean; readonly peutApprouver: boolean }; readonly onReviser: Proprietes["onReviser"];
  readonly onApprouve: Proprietes["onApprouve"] }) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const approbation = useApprouverBudget();
  const { budget } = detail;
  const approuver = () => approbation.mutate({ id: budget.id, version: budget.version },
    { onSuccess: () => onApprouve(t("budgets.annonce.approuve", { site: budget.siteNom, exercice: budget.exercice })) });
  return (
    <>
      <dl className="resume-demande">
        <dt>{t("budgets.detail.prestataire")}</dt><dd>{budget.prestataireNom}</dd>
        <dt>{t("budgets.detail.etat")}</dt><dd>{t(`budgets.etat.${budget.etat}`)}</dd>
        <dt>{t("budgets.detail.annuel")}</dt><dd>{devise(budget.montantAnnuel, budget.devise)}</dd>
      </dl>
      <Montants detail={detail} />
      <Revisions detail={detail} />
      {approbation.isError && <AlerteErreur erreur={approbation.error} />}
      <div className="actions">
        {droits.peutSaisir && (
          <button type="button" onClick={() => onReviser({ id: budget.id, siteNom: budget.siteNom, prestataireNom: budget.prestataireNom,
            exercice: budget.exercice, montants: detail.montants, version: budget.version })}>{t("budgets.detail.reviser")}</button>
        )}
        {droits.peutApprouver && budget.etat === "BROUILLON" && (
          <button type="button" disabled={approbation.isPending} onClick={approuver}>{t("budgets.detail.approuver")}</button>
        )}
      </div>
      {droits.peutApprouver && budget.etat === "BROUILLON" && <p>{t("budgets.detail.separation")}</p>}
    </>
  );
}

/** Budget, ses montants, ses révisions ; révision et approbation sur la version lue (une autre personne que l'auteur approuve). */
export function ModaleBudget({ budgetId, titre, peutSaisir, peutApprouver, onReviser, onApprouve, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const budget = useBudget(budgetId);
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      {budget.isPending && <p role="status">{t("commun.chargement")}</p>}
      {budget.isError && <AlerteErreur erreur={budget.error} />}
      {budget.data !== undefined && <Contenu detail={budget.data} droits={{ peutSaisir, peutApprouver }} onReviser={onReviser}
        onApprouve={onApprouve} />}
    </ModaleDialogue>
  );
}
