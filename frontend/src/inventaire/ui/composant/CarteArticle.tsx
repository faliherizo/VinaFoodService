import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCompter } from "../../application/cas-utilisation/usePrisesInventaire";
import type { LignePrise, Reference } from "../../domaine/modele/Inventaire";
import { formaterPourcentage, formaterQuantite, quantiteApresPas } from "../../domaine/regle/quantites";
import { libelleReference } from "../../domaine/regle/references";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly priseId: string;
  readonly ligne: LignePrise;
  readonly unites: readonly Reference[];
  /** Comptage permis : `inventaire.ecrire` et prise en cours ; sinon la carte se lit seulement. */
  readonly estModifiable: boolean;
}

/** Écart hors seuil (EF-63), relié au champ et annoncé : recompter, ou confirmer le compte. */
function MessageEcart({ id, ligne, unites }: { readonly id: string; readonly ligne: LignePrise; readonly unites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const theorique = ligne.theorique === null ? "—" : quantite(ligne.theorique, ligne.unitePrincipaleId);
  const pourcentage = formaterPourcentage(ligne.ecartPourcentage, i18n.language);
  return (
    <p id={id} role="alert" className="message-ecart">
      <strong>{t("inventaire.comptage.attention")}</strong>{" "}
      {pourcentage === null ? t("inventaire.comptage.ecartSansPourcentage", { theorique })
        : t("inventaire.comptage.ecart", { pourcentage, theorique })}
    </p>
  );
}

/** Ce que l'on sait de la ligne : compte enregistré, théorique quand il est révélé (sans aveugle, à confirmer, prise terminée). */
function EtatLigne({ ligne, unites }: { readonly ligne: LignePrise; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  return (
    <p className="etat-article">
      {ligne.quantite === null ? t("inventaire.comptage.nonCompte")
        : t("inventaire.comptage.compte", { quantite: quantite(ligne.quantite, ligne.unitePrincipaleId) })}
      {ligne.theorique !== null && !ligne.aConfirmer && (
        <span className="detail-quantite">{t("inventaire.comptage.theorique", { quantite: quantite(ligne.theorique, ligne.unitePrincipaleId) })}</span>
      )}
    </p>
  );
}

interface ProprietesSaisie {
  readonly ligne: LignePrise;
  readonly unites: readonly Reference[];
  readonly enCours: boolean;
  readonly erreur: unknown;
  readonly onCompter: (quantite: string, uniteId: string, confirme: boolean) => void;
}

/** Saisie du compte : unité de compte, « − », quantité, « + » (56 px), puis enregistrer ou confirmer. */
function SaisieCompte({ ligne, unites, enCours, erreur, onCompter }: ProprietesSaisie) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const [saisie, setSaisie] = useState(ligne.quantite === null ? "" : formaterQuantite(ligne.quantite, i18n.language).replace(/\s/g, ""));
  const [uniteId, setUniteId] = useState(ligne.unitePrincipaleId);
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("quantite") : undefined;
  const decrits = [ligne.aConfirmer ? `${id}-ecart` : null, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => { evenement.preventDefault(); onCompter(saisie, uniteId, false); };
  return (
    <form onSubmit={soumettre} noValidate className="saisie-compte">
      <div className="champ">
        <label htmlFor={`${id}-unite`}>{t("inventaire.comptage.unite")}</label>
        <select id={`${id}-unite`} value={uniteId} onChange={(evenement) => setUniteId(evenement.currentTarget.value)}>
          {ligne.unites.map((unite) => <option key={unite} value={unite}>{libelleReference(unites, unite, i18n.language)}</option>)}
        </select>
      </div>
      <label htmlFor={`${id}-quantite`}>{t("inventaire.comptage.quantite")}</label>
      <div className="compteur">
        <button type="button" className="pas" aria-label={t("inventaire.comptage.moins", { nom: ligne.nom })}
          onClick={() => setSaisie(quantiteApresPas(saisie, -1, i18n.language))}>−</button>
        <input id={`${id}-quantite`} inputMode="decimal" value={saisie} onChange={(evenement) => setSaisie(evenement.currentTarget.value)}
          aria-invalid={code !== undefined || ligne.aConfirmer} aria-describedby={decrits === "" ? undefined : decrits} />
        <button type="button" className="pas" aria-label={t("inventaire.comptage.plus", { nom: ligne.nom })}
          onClick={() => setSaisie(quantiteApresPas(saisie, 1, i18n.language))}>+</button>
      </div>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {ligne.aConfirmer && <MessageEcart id={`${id}-ecart`} ligne={ligne} unites={unites} />}
      <div className="actions">
        <button type="submit" disabled={enCours}>{t("inventaire.comptage.enregistrer", { nom: ligne.nom })}</button>
        {ligne.aConfirmer && <button type="button" disabled={enCours} onClick={() => onCompter(saisie, uniteId, true)}>
          {t("inventaire.comptage.confirmer", { nom: ligne.nom })}</button>}
      </div>
    </form>
  );
}

/** Carte d'un article de la prise (maquette 14, tablette) ; la réponse du serveur remplace la ligne affichée. */
export function CarteArticle({ priseId, ligne: initiale, unites, estModifiable }: Proprietes) {
  const id = useId();
  const comptage = useCompter(priseId);
  const [ligne, setLigne] = useState(initiale);
  const compter = (quantite: string, uniteId: string, confirme: boolean) => {
    comptage.mutate({ denreeId: ligne.denreeId, saisie: { quantite, uniteId, confirme } }, { onSuccess: setLigne });
  };
  const erreur = comptage.error;
  const erreurDeChamp = erreur instanceof ErreurApi && erreur.erreurDuChamp("quantite") !== undefined;
  return (
    <li className="carte-article" aria-labelledby={id}>
      <h3 id={id}>{ligne.nom}</h3>
      <EtatLigne ligne={ligne} unites={unites} />
      {estModifiable && <SaisieCompte ligne={ligne} unites={unites} enCours={comptage.isPending} erreur={erreur} onCompter={compter} />}
      {erreur !== null && !erreurDeChamp && <AlerteErreur erreur={erreur} />}
    </li>
  );
}
