import { useEffect } from "react";
import { rotulo, TIPOS_QUARTO } from "../../servicos/rotulos";
import { formatarData, nomePorId, rotuloSituacao } from "./formatoQuarto";
import "./painelLeitos.css";

export default function DetalhesQuarto({ quarto, internacoes, pacientes, aoFechar, aoEditar }) {
  const ocupacao = quarto.ocupacaoAtual ?? 0;
  const historico = (internacoes ?? [])
    .filter((internacao) => String(internacao.quartoId) === String(quarto.id))
    .sort((a, b) => String(b.dataEntrada).localeCompare(String(a.dataEntrada)));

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

  return (
    <div className="detalhes-quarto" role="dialog" aria-modal="true" aria-labelledby="detalhes-quarto-titulo" onClick={fecharSeFundo}>
      <div className="detalhes-quarto__corpo">
        <header className="detalhes-quarto__topo">
          <div>
            <p className="detalhes-quarto__etiqueta">{rotuloSituacao(quarto.situacao)}</p>
            <h2 id="detalhes-quarto-titulo">Quarto {quarto.numeroIdentificacao || "—"}</h2>
          </div>
          <button type="button" className="detalhes-quarto__fechar" onClick={aoFechar}>
            Fechar
          </button>
        </header>
        <dl className="detalhes-quarto__dados">
          <div>
            <dt>Número</dt>
            <dd>{quarto.numeroIdentificacao || "—"}</dd>
          </div>
          <div>
            <dt>Andar</dt>
            <dd>{quarto.andar ?? "—"}</dd>
          </div>
          <div>
            <dt>Tipo</dt>
            <dd>{rotulo(TIPOS_QUARTO, quarto.tipo)}</dd>
          </div>
          <div>
            <dt>Capacidade</dt>
            <dd>{quarto.capacidadeMaxima ?? "—"}</dd>
          </div>
          <div>
            <dt>Ocupação</dt>
            <dd>
              {ocupacao}/{quarto.capacidadeMaxima ?? "—"}
            </dd>
          </div>
          <div>
            <dt>Status</dt>
            <dd>{rotuloSituacao(quarto.situacao)}</dd>
          </div>
          <div className="detalhes-quarto__largo">
            <dt>Histórico de internações</dt>
            <dd>
              {historico.length === 0 ? (
                "Nenhuma internação neste quarto."
              ) : (
                <ul className="detalhes-quarto__historico">
                  {historico.map((internacao) => (
                    <li key={internacao.id}>
                      {nomePorId(pacientes, internacao.pacienteId) || "Paciente"} · entrada{" "}
                      {formatarData(internacao.dataEntrada)} · saída{" "}
                      {internacao.dataEfetivaAlta ? formatarData(internacao.dataEfetivaAlta) : "em aberto"}
                    </li>
                  ))}
                </ul>
              )}
            </dd>
          </div>
        </dl>
        <div className="detalhes-quarto__acoes">
          <button type="button" onClick={() => aoEditar(quarto)}>
            Editar quarto
          </button>
        </div>
      </div>
    </div>
  );
}
