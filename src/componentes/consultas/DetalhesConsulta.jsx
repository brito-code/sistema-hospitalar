import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import {
  ACOES_CONSULTA,
  ESPECIALIDADES,
  rotulo,
  ROTULOS_ACAO_CONSULTA,
  STATUS_CONSULTA,
  TIPOS_CONSULTA,
} from "../../servicos/rotulos";
import { formatarData, nomePorId } from "./formatoConsulta";
import "./DetalhesConsulta.css";

/**
 * Detalhe da consulta com as ações que a API permite no status atual.
 * aoExecutar(acao, consulta, extra) chama o endpoint correspondente e devolve a consulta resultante.
 */
export default function DetalhesConsulta({ consulta, pacientes, profissionais, aoFechar, aoExecutar }) {
  const [processando, setProcessando] = useState("");
  const [erro, setErro] = useState("");
  const [painel, setPainel] = useState(null);
  const [novaData, setNovaData] = useState(consulta.data ?? "");
  const [novoHorario, setNovoHorario] = useState(consulta.horario ?? "");
  const [observacoes, setObservacoes] = useState(consulta.observacoesMedicas ?? "");

  useEffect(() => {
    function fecharComEsc(evento) {
      if (evento.key === "Escape") aoFechar();
    }
    document.addEventListener("keydown", fecharComEsc);
    return () => document.removeEventListener("keydown", fecharComEsc);
  }, [aoFechar]);

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoFechar();
  }

  async function executar(acao, extra) {
    if ((acao === "reagendar" || acao === "concluir") && painel !== acao) {
      setPainel(acao);
      setErro("");
      return;
    }
    if (acao === "reagendar" && (!novaData || !novoHorario)) {
      setErro("Informe a nova data e o novo horário.");
      return;
    }
    setProcessando(acao);
    setErro("");
    try {
      await aoExecutar(acao, consulta, extra);
      setPainel(null);
    } catch (falha) {
      setErro(mensagemDeErro(falha));
    } finally {
      setProcessando("");
    }
  }

  const acoes = ACOES_CONSULTA[consulta.status] ?? [];

  return (
    <div
      className="detalhes-consulta"
      role="dialog"
      aria-modal="true"
      aria-labelledby="detalhes-consulta-titulo"
      onClick={fecharSeFundo}
    >
      <div className="detalhes-consulta__corpo" aria-busy={Boolean(processando)}>
        <header className="detalhes-consulta__topo">
          <div>
            <p className="detalhes-consulta__etiqueta">
              Consulta {rotulo(TIPOS_CONSULTA, consulta.tipo).toLowerCase()} · {rotulo(STATUS_CONSULTA, consulta.status)}
            </p>
            <h2 id="detalhes-consulta-titulo">
              {formatarData(consulta.data)} · {consulta.horario || "—"}
            </h2>
          </div>
          <button type="button" className="detalhes-consulta__fechar" onClick={aoFechar}>
            Fechar
          </button>
        </header>
        <dl className="detalhes-consulta__dados">
          <div>
            <dt>Tipo</dt>
            <dd>{rotulo(TIPOS_CONSULTA, consulta.tipo)}</dd>
          </div>
          <div>
            <dt>Status</dt>
            <dd>{rotulo(STATUS_CONSULTA, consulta.status)}</dd>
          </div>
          <div>
            <dt>Paciente</dt>
            <dd>{nomePorId(pacientes, consulta.pacienteId) || "—"}</dd>
          </div>
          <div>
            <dt>Profissional</dt>
            <dd>{nomePorId(profissionais, consulta.profissionalId) || "—"}</dd>
          </div>
          <div>
            <dt>Especialidade</dt>
            <dd>{rotulo(ESPECIALIDADES, consulta.especialidade)}</dd>
          </div>
          <div className="detalhes-consulta__largo">
            <dt>Motivo</dt>
            <dd>{consulta.motivo || "—"}</dd>
          </div>
          <div className="detalhes-consulta__largo">
            <dt>Observações</dt>
            <dd>{consulta.observacoesMedicas || "Sem observações."}</dd>
          </div>
        </dl>

        {painel === "reagendar" ? (
          <div className="detalhes-consulta__extra">
            <label htmlFor="reagendar-data">
              Nova data
              <input id="reagendar-data" type="date" value={novaData} onChange={(e) => setNovaData(e.target.value)} />
            </label>
            <label htmlFor="reagendar-hora">
              Novo horário
              <input id="reagendar-hora" type="time" value={novoHorario} onChange={(e) => setNovoHorario(e.target.value)} />
            </label>
          </div>
        ) : null}

        {painel === "concluir" ? (
          <div className="detalhes-consulta__extra">
            <label htmlFor="concluir-observacoes" className="detalhes-consulta__largo">
              Observações do atendimento
              <textarea
                id="concluir-observacoes"
                rows={3}
                value={observacoes}
                onChange={(e) => setObservacoes(e.target.value)}
              />
            </label>
          </div>
        ) : null}

        {erro ? (
          <p className="erro-api" role="alert">
            {erro}
          </p>
        ) : null}

        <div className="detalhes-consulta__acoes">
          {acoes.length === 0 ? (
            <p className="estado-api">Consulta encerrada: não há mais ações para este status.</p>
          ) : null}
          {painel ? (
            <button type="button" onClick={() => setPainel(null)} disabled={Boolean(processando)}>
              Voltar
            </button>
          ) : null}
          {acoes
            .filter((acao) => !painel || acao === painel)
            .map((acao) => (
              <button
                key={acao}
                type="button"
                className={acao === "cancelar" || acao === "naoCompareceu" ? "detalhes-consulta__perigo" : undefined}
                disabled={Boolean(processando)}
                onClick={() =>
                  executar(acao, acao === "reagendar" ? { data: novaData, horario: novoHorario } : { observacoes })
                }
              >
                {processando === acao
                  ? "Enviando..."
                  : painel === acao
                    ? `Confirmar: ${ROTULOS_ACAO_CONSULTA[acao].toLowerCase()}`
                    : ROTULOS_ACAO_CONSULTA[acao]}
              </button>
            ))}
        </div>
      </div>
    </div>
  );
}
