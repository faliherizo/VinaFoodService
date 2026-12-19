import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { useSaisirRegistre } from "../../application/cas-utilisation/useSynchronisation";
import type { JourneePaquet, LieuPaquet, ProductionPaquet } from "../../domaine/modele/Synchronisation";
import { lireQuantite, metsDuRepas, premierRepasPlanifie, texteFacultatif } from "../../domaine/regle/registres";
import { choisi } from "../../domaine/regle/synchronisation";
import { ChampChoix, ChampSaisie, PiedFormulaire } from "./ChampsHorsLigne";

interface Repas {
  readonly typeRepasId: string;
  readonly recetteId: string;
}

function repasInitial(journee: JourneePaquet): Repas {
  const typeRepasId = premierRepasPlanifie(journee);
  return { typeRepasId, recetteId: metsDuRepas(journee, typeRepasId)[0]?.recetteId ?? "" };
}

/** Type de repas puis mets planifié du jour : changer de repas reprend son premier mets. */
function ChoixRepas({ journee, repas, onChanger }: { readonly journee: JourneePaquet; readonly repas: Repas;
  readonly onChanger: (repas: Repas) => void }) {
  const { t, i18n } = useTranslation();
  const typesPlanifies = journee.typesRepas.filter((type) => metsDuRepas(journee, type.id).length > 0);
  return (
    <>
      <ChampChoix libelle={t("synchronisation.registres.typeRepas")} valeur={repas.typeRepasId}
        onChanger={(typeRepasId) => { onChanger({ typeRepasId, recetteId: metsDuRepas(journee, typeRepasId)[0]?.recetteId ?? "" }); }}>
        {typesPlanifies.map((type) => <option key={type.id} value={type.id}>{libelleTraduit(type.libelles, i18n.language, type.code)}</option>)}
      </ChampChoix>
      <ChampChoix libelle={t("synchronisation.registres.mets")} valeur={repas.recetteId}
        onChanger={(recetteId) => { onChanger({ ...repas, recetteId }); }}>
        {metsDuRepas(journee, repas.typeRepasId).map((mets) => <option key={mets.recetteId} value={mets.recetteId}>
          {t("synchronisation.registres.metsPlanifie", { nom: mets.nomMets, planifiee: mets.planifiee })}</option>)}
      </ChampChoix>
    </>
  );
}

function metsChoisi(journee: JourneePaquet, repas: Repas): ProductionPaquet {
  return choisi(journee.productions, (mets) => mets.typeRepasId === repas.typeRepasId && mets.recetteId === repas.recetteId);
}

function PortionsDuMets({ journee }: { readonly journee: JourneePaquet }) {
  const { t } = useTranslation();
  const saisir = useSaisirRegistre();
  const [repas, setRepas] = useState(() => repasInitial(journee));
  const [saisie, setSaisie] = useState({ produite: "", servie: "", motif: "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const produite = lireQuantite(saisie.produite, false);
    const servie = lireQuantite(saisie.servie, false);
    const estValide = produite.estValide && servie.estValide && (produite.valeur !== null || servie.valeur !== null);
    setErreur(estValide ? null : "synchronisation.registres.portionsRequises");
    if (!estValide) return;
    const mets = metsChoisi(journee, repas);
    saisir.mutate({ designation: mets.nomMets, saisie: { type: "PRODUCTION_REPAS", production: { ...repas, planifiee: mets.planifiee,
      produite: produite.valeur, servie: servie.valeur, motifEcart: texteFacultatif(saisie.motif) } } },
    { onSuccess: () => { setSaisie({ produite: "", servie: "", motif: "" }); } });
  };
  return (
    <form aria-labelledby="titre-production" onSubmit={soumettre} noValidate>
      <h3 id="titre-production">{t("synchronisation.registres.titreProduction")}</h3>
      <ChoixRepas journee={journee} repas={repas} onChanger={setRepas} />
      <ChampSaisie libelle={t("synchronisation.registres.produite")} valeur={saisie.produite}
        onChanger={(produite) => { setSaisie({ ...saisie, produite }); }} />
      <ChampSaisie libelle={t("synchronisation.registres.servie")} valeur={saisie.servie}
        onChanger={(servie) => { setSaisie({ ...saisie, servie }); }} />
      <ChampSaisie libelle={t("synchronisation.registres.motifEcart")} type="text" valeur={saisie.motif}
        aide={t("synchronisation.registres.aideMotifEcart", { seuil: journee.seuilEcartPourcentage })}
        onChanger={(motif) => { setSaisie({ ...saisie, motif }); }} />
      <PiedFormulaire erreur={erreur === null ? null : t(erreur)} libelle={t("synchronisation.registres.enregistrerProduction")}
        estBloque={saisir.isPending} />
    </form>
  );
}

function SurplusDuMets({ journee, lieux }: { readonly journee: JourneePaquet; readonly lieux: readonly LieuPaquet[] }) {
  const { t } = useTranslation();
  const saisir = useSaisirRegistre();
  const [repas, setRepas] = useState(() => repasInitial(journee));
  const [saisie, setSaisie] = useState({ portions: "", lieuId: "", limite: "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const portions = lireQuantite(saisie.portions, true);
    setErreur(portions.estValide ? null : "synchronisation.saisie.quantiteRequise");
    if (!portions.estValide || portions.valeur === null) return;
    const mets = metsChoisi(journee, repas);
    saisir.mutate({ designation: t("synchronisation.registres.designationSurplus", { mets: mets.nomMets }), saisie: {
      type: "SURPLUS_REPAS", surplus: { ...repas, portions: portions.valeur, lieuId: texteFacultatif(saisie.lieuId),
        utiliserAuPlusTard: texteFacultatif(saisie.limite) } } },
    { onSuccess: () => { setSaisie({ ...saisie, portions: "", limite: "" }); } });
  };
  return (
    <form aria-labelledby="titre-surplus" onSubmit={soumettre} noValidate>
      <h3 id="titre-surplus">{t("synchronisation.registres.titreSurplus")}</h3>
      <ChoixRepas journee={journee} repas={repas} onChanger={setRepas} />
      <ChampSaisie libelle={t("synchronisation.registres.portions")} valeur={saisie.portions}
        onChanger={(portions) => { setSaisie({ ...saisie, portions }); }} />
      <ChampChoix libelle={t("synchronisation.registres.lieu")} valeur={saisie.lieuId}
        onChanger={(lieuId) => { setSaisie({ ...saisie, lieuId }); }}>
        <option value="">{t("synchronisation.registres.aucunLieu")}</option>
        {lieux.map((lieu) => <option key={lieu.id} value={lieu.id}>{lieu.nom}</option>)}
      </ChampChoix>
      <ChampSaisie libelle={t("synchronisation.registres.utiliserAuPlusTard")} type="date" valeur={saisie.limite}
        aide={t("synchronisation.registres.aideLimite")} onChanger={(limite) => { setSaisie({ ...saisie, limite }); }} />
      <PiedFormulaire erreur={erreur === null ? null : t(erreur)} libelle={t("synchronisation.registres.enregistrerSurplus")}
        estBloque={saisir.isPending} />
    </form>
  );
}

/**
 * Registre de production du jour, hors ligne (VF-40 ; EF-38) : portions produites et servies d'un mets planifié, surplus du repas.
 * Absent si la personne ne peut pas enregistrer la production ; sans mets planifié ce jour, rien à saisir.
 */
export function FormulaireProduction({ journee, lieux }: { readonly journee: JourneePaquet | null;
  readonly lieux: readonly LieuPaquet[] }) {
  const { t } = useTranslation();
  if (journee === null) return null;
  if (premierRepasPlanifie(journee) === "") return <p>{t("synchronisation.registres.aucunMets")}</p>;
  return (
    <>
      <PortionsDuMets journee={journee} />
      <SurplusDuMets journee={journee} lieux={lieux} />
    </>
  );
}
