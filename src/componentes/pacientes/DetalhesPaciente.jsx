import { useEffect, useMemo, useState } from "react";
import { mensagemDeErro, pacientesApi } from "../../servicos/api";
import { MODALIDADES, rotulo, rotuloSituacaoAtendimento } from "../../servicos/rotulos";
import { enderecoTexto, formatarData } from "./formatoPaciente";
import "./DetalhesPaciente.css";

/**
 * Prontuário do paciente. O histórico vem de GET /pacientes/{id}/atendimentos (todas as modalidades);
 * consultas e internações são completadas com os dados já carregados (motivo, quarto, alta).
 */
export default function DetalhesPaciente({
  paciente,
  consultas,
  internacoes,
  profissionais,
  quartos,
  versao,
  aoFechar,
  aoEditar,
}) {
  const [atendimentos, setAtendimentos] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0);

  useEffect(() => {
    function fecharComEsc(evento) {
      if (evento.key === "Escape") aoFechar();
    }
    document.addEventListener("keydown", fecharComEsc);
    return () => document.removeEventListener("keydown", fecharComEsc);
  }, [aoFechar]);

  useEffect(() => {
    let ativo = true;
    pacientesApi
      .atendimentos(paciente.id)
      .then((lista) => {
        if (!ativo) return;
        setAtendimentos(lista);
        setErro("");
      })
      .catch((falha) => ativo && setErro(mensagemDeErro(falha)))
      .finally(() => ativo && setCarregando(false));
    return () => {
      ativo = false;
    };
  }, [paciente.id, tentativa, versao]);

  function tentarDeNovo() {
    setCarregando(true);
    setErro("");
    setTentativa((atual) => atual + 1);
  }

  const eventos = useMemo(
    () =>
      atendimentos
        .map((atendimento) => descreverAtendimento(atendimento, { consultas, internacoes, profissionais, quartos }))
        .sort((a, b) => `${b.data}${b.horario}`.localeCompare(`${a.data}${a.horario}`)),
    [atendimentos, consultas, internacoes, profissionais, quartos],
  );

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoFechar();
  }

  return (
    <div
      className="detalhes-paciente"
      role="dialog"
      aria-modal="true"
      aria-labelledby="detalhes-paciente-titulo"
      onClick={fecharSeFundo}
    >
      <div className="detalhes-paciente__corpo">
        <header className="detalhes-paciente__topo">
          <div>
            <p className="detalhes-paciente__etiqueta">Prontuário</p>
            <h2 id="detalhes-paciente-titulo">{paciente.nome || "Paciente"}</h2>
          </div>
          <button type="button" className="detalhes-paciente__fechar" onClick={aoFechar}>
            Fechar
          </button>
        </header>

        <dl className="detalhes-paciente__dados">
          <div>
            <dt>CPF</dt>
            <dd>{paciente.cpf || "—"}</dd>
          </div>
          <div>
            <dt>Nascimento</dt>
            <dd>
              {formatarData(paciente.dataNascimento)}
              {paciente.idade !== null && paciente.idade !== undefined ? ` · ${paciente.idade} anos` : ""}
            </dd>
          </div>
          <div>
            <dt>Telefone</dt>
            <dd>{paciente.telefone || "—"}</dd>
          </div>
          <div>
            <dt>E-mail</dt>
            <dd>{paciente.email || "—"}</dd>
          </div>
          <div className="detalhes-paciente__largo">
            <dt>Endereço</dt>
            <dd>{enderecoTexto(paciente.endereco) || "—"}</dd>
          </div>
        </dl>

        <section className="detalhes-paciente__historico" aria-label="Histórico médico" aria-busy={carregando}>
          <h3>Histórico de atendimentos</h3>
          {carregando ? (
            <p className="detalhes-paciente__vazio">Carregando histórico...</p>
          ) : erro ? (
            <div className="erro-api" role="alert">
              <p>{erro}</p>
              <button type="button" onClick={tentarDeNovo}>
                Tentar novamente
              </button>
            </div>
          ) : eventos.length === 0 ? (
            <p className="detalhes-paciente__vazio">Este paciente ainda não possui atendimentos registrados.</p>
          ) : (
            <ol className="detalhes-paciente__linha">
              {eventos.map((evento) => (
                <li key={evento.id}>
                  <span className="detalhes-paciente__tipo">{evento.tipo}</span>
                  <strong>
                    {formatarData(evento.data)}
                    {evento.horario ? ` · ${evento.horario}` : ""}
                    {` · ${evento.situacao}`}
                  </strong>
                  <p>{evento.titulo}</p>
                  <p>{evento.complemento}</p>
                  <p>{evento.detalhe}</p>
                </li>
              ))}
            </ol>
          )}
        </section>

        <div className="detalhes-paciente__acoes">
          <button type="button" onClick={() => aoEditar(paciente)}>
            Editar paciente
          </button>
        </div>
      </div>
    </div>
  );
}

function descreverAtendimento(atendimento, { consultas, internacoes, profissionais, quartos }) {
  const profissional = nomeDe(profissionais, atendimento.profissionalId);
  const base = {
    id: `${atendimento.modalidade}-${atendimento.id}`,
    tipo: rotulo(MODALIDADES, atendimento.modalidade),
    data: atendimento.data,
    horario: atendimento.horario,
    situacao: rotuloSituacaoAtendimento(atendimento.situacao),
    titulo: rotulo(MODALIDADES, atendimento.modalidade),
    complemento: profissional,
    detalhe: atendimento.observacoes || "Sem observações.",
  };

  if (atendimento.modalidade === "CONSULTA") {
    const consulta = (consultas ?? []).find((item) => item.id === atendimento.id);
    return { ...base, titulo: consulta?.motivo || "Consulta" };
  }

  if (atendimento.modalidade === "INTERNACAO") {
    const internacao = (internacoes ?? []).find((item) => item.id === atendimento.id);
    if (!internacao) return base;
    return {
      ...base,
      horario: "",
      titulo: `Quarto ${numeroDe(quartos, internacao.quartoId)}`,
      complemento: `${profissional} · entrada ${formatarData(internacao.dataEntrada)} · saída ${
        internacao.dataEfetivaAlta ? formatarData(internacao.dataEfetivaAlta) : "em aberto"
      }`,
    };
  }

  return base;
}

function nomeDe(profissionais, id) {
  if (!Array.isArray(profissionais)) return "Profissional não identificado";
  return profissionais.find((item) => item.id === id)?.nome ?? "Profissional não identificado";
}

function numeroDe(quartos, id) {
  if (!Array.isArray(quartos)) return "não identificado";
  return quartos.find((item) => item.id === id)?.numeroIdentificacao ?? "não identificado";
}
