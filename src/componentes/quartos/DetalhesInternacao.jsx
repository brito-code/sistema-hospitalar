import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import { formatarData, nomePorId, quartoPorId } from "./formatoQuarto";
import "./painelLeitos.css";

function hoje() {
  const agora = new Date();
  return `${agora.getFullYear()}-${String(agora.getMonth() + 1).padStart(2, "0")}-${String(agora.getDate()).padStart(2, "0")}`;
}

/** Detalhe da internação. Se estiver em aberto, permite registrar a alta (PATCH /internacoes/{id}/alta). */
export default function DetalhesInternacao({ internacao, pacientes, profissionais, quartos, aoFechar, aoDarAlta }) {
  const quarto = quartoPorId(quartos, internacao.quartoId);
  const [dataAlta, setDataAlta] = useState(hoje());
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState("");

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

  async function registrarAlta() {
    if (!dataAlta) {
      setErro("Informe a data da alta.");
      return;
    }
    setEnviando(true);
    setErro("");
    try {
      await aoDarAlta(internacao, dataAlta);
    } catch (falha) {
      setErro(mensagemDeErro(falha));
      setEnviando(false);
    }
  }

  return (
    <div
      className="detalhes-internacao"
      role="dialog"
      aria-modal="true"
      aria-labelledby="detalhes-internacao-titulo"
      onClick={fecharSeFundo}
    >
      <div className="detalhes-internacao__corpo" aria-busy={enviando}>
        <header className="detalhes-internacao__topo">
          <div>
            <p className="detalhes-internacao__etiqueta">{internacao.dataEfetivaAlta ? "Alta registrada" : "Em aberto"}</p>
            <h2 id="detalhes-internacao-titulo">{nomePorId(pacientes, internacao.pacienteId) || "Internação"}</h2>
          </div>
          <button type="button" className="detalhes-internacao__fechar" onClick={aoFechar}>
            Fechar
          </button>
        </header>
        <dl className="detalhes-internacao__dados">
          <div>
            <dt>Paciente</dt>
            <dd>{nomePorId(pacientes, internacao.pacienteId) || "—"}</dd>
          </div>
          <div>
            <dt>Profissional</dt>
            <dd>{nomePorId(profissionais, internacao.profissionalId) || "—"}</dd>
          </div>
          <div>
            <dt>Quarto</dt>
            <dd>{quarto ? `${quarto.numeroIdentificacao} · ${quarto.andar}º andar` : "—"}</dd>
          </div>
          <div>
            <dt>Dias internado</dt>
            <dd>{internacao.diasInternado ?? "—"}</dd>
          </div>
          <div>
            <dt>Data de entrada</dt>
            <dd>{formatarData(internacao.dataEntrada)}</dd>
          </div>
          <div>
            <dt>Previsão de alta</dt>
            <dd>{formatarData(internacao.dataPrevistaAlta)}</dd>
          </div>
          <div>
            <dt>Alta efetiva</dt>
            <dd>{internacao.dataEfetivaAlta ? formatarData(internacao.dataEfetivaAlta) : "Em aberto"}</dd>
          </div>
          <div className="detalhes-internacao__largo">
            <dt>Observações</dt>
            <dd>{internacao.observacoes || "Sem observações."}</dd>
          </div>
        </dl>

        {internacao.dataEfetivaAlta ? null : (
          <div className="detalhes-internacao__alta">
            <label htmlFor="internacao-data-alta">
              Data da alta
              <input
                id="internacao-data-alta"
                type="date"
                value={dataAlta}
                min={internacao.dataEntrada || undefined}
                onChange={(evento) => setDataAlta(evento.target.value)}
              />
            </label>
            <div className="detalhes-internacao__acoes">
              <button type="button" onClick={registrarAlta} disabled={enviando}>
                {enviando ? "Registrando..." : "Registrar alta"}
              </button>
            </div>
          </div>
        )}
        {erro ? (
          <p className="erro-api" role="alert">
            {erro}
          </p>
        ) : null}
      </div>
    </div>
  );
}
