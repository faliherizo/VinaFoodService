import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSaisirCompte } from "../../application/cas-utilisation/useSynchronisation";
import type { LignePrisePaquet, PrisePaquet } from "../../domaine/modele/Synchronisation";
import { choisi } from "../../domaine/regle/synchronisation";

function FormulairePrise({ prise, premiere }: { readonly prise: PrisePaquet; readonly premiere: LignePrisePaquet }) {
  const { t } = useTranslation();
  const saisir = useSaisirCompte();
  const [denreeId, setDenreeId] = useState(premiere.denreeId);
  const [quantite, setQuantite] = useState("");
  const [estConfirme, setEstConfirme] = useState(false);
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const estInvalide = quantite.trim() === "" || Number(quantite) < 0;
    setErreur(estInvalide ? "synchronisation.saisie.quantiteRequise" : null);
    if (estInvalide) return;
    const ligne = choisi(prise.lignes, (candidate) => candidate.denreeId === denreeId);
    saisir.mutate({ designation: ligne.denreeNom, compte: { priseId: prise.id, denreeId: ligne.denreeId, quantite: Number(quantite),
      uniteId: ligne.uniteId, estConfirme } }, { onSuccess: () => { setQuantite(""); setEstConfirme(false); } });
  };
  return (
    <form aria-labelledby="titre-compte" onSubmit={soumettre} noValidate>
      <h3 id="titre-compte">{t("synchronisation.saisie.titreCompte")}</h3>
      <label htmlFor="compte-denree">{t("synchronisation.saisie.denree")}</label>
      <select id="compte-denree" value={denreeId} onChange={(evenement) => { setDenreeId(evenement.target.value); }}>
        {prise.lignes.map((ligne) => <option key={ligne.denreeId} value={ligne.denreeId}>{ligne.denreeNom}</option>)}
      </select>
      <label htmlFor="compte-quantite">{t("synchronisation.saisie.quantiteComptee")}</label>
      <input id="compte-quantite" type="number" inputMode="decimal" min="0" step="any" value={quantite}
        aria-describedby="compte-unite" onChange={(evenement) => { setQuantite(evenement.target.value); }} />
      <p id="compte-unite" className="detail-ligne">{t("synchronisation.saisie.unitePrincipale")}</p>
      <label className="case"><input type="checkbox" checked={estConfirme}
        onChange={(evenement) => { setEstConfirme(evenement.target.checked); }} />{t("synchronisation.saisie.ecartConfirme")}</label>
      {erreur !== null && <p className="erreur-champ" role="alert">{t(erreur)}</p>}
      <div className="actions"><button type="submit" disabled={saisir.isPending}>{t("synchronisation.saisie.ajouterCompte")}</button></div>
    </form>
  );
}

/** Compte d'une denrée à la prise d'inventaire en cours, hors ligne (VF-11 sur tablette), dans l'unité principale de la denrée. */
export function FormulaireCompte({ prise }: { readonly prise: PrisePaquet | null }) {
  const { t } = useTranslation();
  const premiere = prise?.lignes[0];
  if (prise === null || premiere === undefined) return <p>{t("synchronisation.saisie.aucunePrise")}</p>;
  return <FormulairePrise prise={prise} premiere={premiere} />;
}
