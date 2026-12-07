export const SITUACOES_QUARTO = ["DISPONIVEL", "OCUPADO"];

export function formatarData(iso) {
  if (typeof iso !== "string" || !iso) return "—";
  const [ano, mes, dia] = iso.split("-");
  if (!ano || !mes || !dia) return iso;
  return `${dia}/${mes}/${ano}`;
}

export function rotuloSituacao(situacao) {
  if (situacao === "OCUPADO") return "Ocupado";
  if (situacao === "DISPONIVEL") return "Disponível";
  return situacao || "—";
}

export function nomePorId(lista, id) {
  if (!Array.isArray(lista)) return "";
  return lista.find((item) => String(item.id) === String(id))?.nome ?? "";
}

export function quartoPorId(quartos, id) {
  if (!Array.isArray(quartos)) return null;
  return quartos.find((quarto) => String(quarto.id) === String(id)) ?? null;
}
