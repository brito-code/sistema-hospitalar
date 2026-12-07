/** Textos de exibição para os enums que a API devolve. */

export const TIPOS_PROFISSIONAL = {
  CLINICO_GERAL: "Clínico geral",
  ESPECIALISTA: "Especialista",
  CIRURGIAO: "Cirurgião",
};

export const ESPECIALIDADES = {
  CARDIOLOGIA: "Cardiologia",
  NEUROLOGIA: "Neurologia",
  ORTOPEDIA: "Ortopedia",
};

export const TIPOS_CONSULTA = {
  ROTINA: "Rotina",
  ESPECIALIZADA: "Especializada",
};

export const STATUS_CONSULTA = {
  AGENDADA: "Agendada",
  CONFIRMADA: "Confirmada",
  EM_ATENDIMENTO: "Em atendimento",
  CONCLUIDA: "Concluída",
  CANCELADA: "Cancelada",
  NAO_COMPARECEU: "Não compareceu",
};

export const TIPOS_QUARTO = {
  ENFERMARIA: "Enfermaria",
  APARTAMENTO: "Apartamento",
  UTI: "UTI",
};

export const MODALIDADES = {
  CONSULTA: "Consulta",
  INTERNACAO: "Internação",
  EMERGENCIA: "Emergência",
  PROCEDIMENTO_CIRURGICO: "Procedimento cirúrgico",
};

/** Situações devolvidas em AtendimentoResponse.situacao (todas as modalidades). */
const SITUACOES_ATENDIMENTO = {
  ...STATUS_CONSULTA,
  ATIVA: "Ativa",
  ALTA: "Alta",
  AGUARDANDO_AVALIACAO: "Aguardando avaliação",
  CONCLUIDO: "Concluído",
  AGENDADO: "Agendado",
  EM_ANDAMENTO: "Em andamento",
  CANCELADO: "Cancelado",
};

export const PRIORIDADES = { BAIXA: "Baixa", MODERADA: "Moderada", ALTA: "Alta", CRITICA: "Crítica" };

export const STATUS_EMERGENCIA = {
  AGUARDANDO_AVALIACAO: "Aguardando avaliação",
  EM_ATENDIMENTO: "Em atendimento",
  CONCLUIDO: "Concluído",
};

export const STATUS_PROCEDIMENTO = {
  AGENDADO: "Agendado",
  EM_ANDAMENTO: "Em andamento",
  CONCLUIDO: "Concluído",
  CANCELADO: "Cancelado",
};

export function rotulo(mapa, valor) {
  if (valor === null || valor === undefined || valor === "") return "—";
  return mapa[valor] ?? String(valor).replace(/_/g, " ").toLowerCase();
}

export function rotuloSituacaoAtendimento(valor) {
  return rotulo(SITUACOES_ATENDIMENTO, valor);
}

/** "Clínico geral", "Cardiologia" ou "Cirurgião · Cardíaca", conforme o tipo do profissional. */
export function rotuloAtuacao(profissional) {
  if (!profissional) return "—";
  if (profissional.tipo === "ESPECIALISTA") return rotulo(ESPECIALIDADES, profissional.especialidade);
  if (profissional.tipo === "CIRURGIAO") {
    return profissional.areaCirurgica ? `Cirurgião · ${profissional.areaCirurgica}` : "Cirurgião";
  }
  return rotulo(TIPOS_PROFISSIONAL, profissional.tipo);
}

/**
 * Transições de status da consulta permitidas pela API (espelha StatusConsulta.java).
 * Cada ação corresponde a um PATCH em /consultas/{id}/...
 */
export const ACOES_CONSULTA = {
  AGENDADA: ["confirmar", "naoCompareceu", "cancelar", "reagendar"],
  CONFIRMADA: ["iniciar", "naoCompareceu", "cancelar", "reagendar"],
  EM_ATENDIMENTO: ["concluir"],
  CONCLUIDA: [],
  CANCELADA: [],
  NAO_COMPARECEU: [],
};

export const ROTULOS_ACAO_CONSULTA = {
  confirmar: "Confirmar",
  iniciar: "Iniciar atendimento",
  concluir: "Concluir",
  naoCompareceu: "Não compareceu",
  cancelar: "Cancelar consulta",
  reagendar: "Reagendar",
};
