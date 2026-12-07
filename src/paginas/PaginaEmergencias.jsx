import { useCallback, useEffect, useState } from "react";
import { emergenciasApi, mensagemDeErro } from "../servicos/api";
import { PRIORIDADES, rotulo, STATUS_EMERGENCIA } from "../servicos/rotulos";
import "./PaginaAtendimentos.css";

const FORM_VAZIO = { pacienteId: "", profissionalId: "", queixaPrincipal: "", prioridade: "" };

function nomeDe(lista, id) {
  return lista.find((item) => item.id === id)?.nome ?? `#${id}`;
}

function formatarHora(dataHora) {
  return dataHora ? new Date(dataHora).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" }) : "—";
}

export default function PaginaEmergencias({ pacientes = [], profissionais = [], ativa = true }) {
  const [emergencias, setEmergencias] = useState([]);
  const [filaPorPrioridade, setFilaPorPrioridade] = useState(true);
  const [somenteFila, setSomenteFila] = useState(false);
  const [form, setForm] = useState(FORM_VAZIO);
  const [aviso, setAviso] = useState(null);
  const [carregando, setCarregando] = useState(false);

  const carregar = useCallback(async () => {
    setCarregando(true);
    try {
      const dados = somenteFila
        ? await emergenciasApi.fila(filaPorPrioridade ? "PRIORIDADE" : "CHEGADA")
        : await emergenciasApi.listar();
      setEmergencias(dados ?? []);
    } catch (erro) {
      setAviso({ tipo: "erro", mensagem: mensagemDeErro(erro) });
    } finally {
      setCarregando(false);
    }
  }, [somenteFila, filaPorPrioridade]);

  useEffect(() => {
    // Busca na API sempre que a aba é aberta ou o filtro muda.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    if (ativa) carregar();
  }, [ativa, carregar]);

  async function executar(acao, mensagem) {
    try {
      await acao();
      setAviso({ tipo: "sucesso", mensagem });
      await carregar();
    } catch (erro) {
      setAviso({ tipo: "erro", mensagem: mensagemDeErro(erro) });
    }
  }

  function registrar(evento) {
    evento.preventDefault();
    return executar(async () => {
      await emergenciasApi.registrar({
        pacienteId: Number(form.pacienteId),
        profissionalId: Number(form.profissionalId),
        queixaPrincipal: form.queixaPrincipal,
        prioridade: form.prioridade || null,
      });
      setForm(FORM_VAZIO);
    }, "Chegada registrada.");
  }

  const campo = (nome) => ({
    value: form[nome],
    onChange: (evento) => setForm((atual) => ({ ...atual, [nome]: evento.target.value })),
  });

  return (
    <section>
      {aviso ? (
        <p className={`pagina-atend__aviso${aviso.tipo === "erro" ? " pagina-atend__aviso--erro" : ""}`} role="status">
          {aviso.mensagem}
        </p>
      ) : null}

      <form className="pagina-atend__form" onSubmit={registrar}>
        <label>
          Paciente
          <select required {...campo("pacienteId")}>
            <option value="">Selecione</option>
            {pacientes.map((p) => (
              <option key={p.id} value={p.id}>{p.nome}</option>
            ))}
          </select>
        </label>
        <label>
          Profissional
          <select required {...campo("profissionalId")}>
            <option value="">Selecione</option>
            {profissionais.map((p) => (
              <option key={p.id} value={p.id}>{p.nome}</option>
            ))}
          </select>
        </label>
        <label>
          Queixa principal
          <input required {...campo("queixaPrincipal")} />
        </label>
        <label>
          Prioridade (opcional)
          <select {...campo("prioridade")}>
            <option value="">Definir na triagem</option>
            {Object.entries(PRIORIDADES).map(([valor, texto]) => (
              <option key={valor} value={valor}>{texto}</option>
            ))}
          </select>
        </label>
        <button type="submit" className="pagina-atend__botao">Registrar chegada</button>
      </form>

      <div className="pagina-atend__barra">
        <label>
          <input type="checkbox" checked={somenteFila} onChange={(e) => setSomenteFila(e.target.checked)} />
          Somente fila de espera
        </label>
        {somenteFila ? (
          <label>
            Ordem
            <select value={filaPorPrioridade ? "PRIORIDADE" : "CHEGADA"}
              onChange={(e) => setFilaPorPrioridade(e.target.value === "PRIORIDADE")}>
              <option value="PRIORIDADE">Prioridade (mais grave primeiro)</option>
              <option value="CHEGADA">Ordem de chegada</option>
            </select>
          </label>
        ) : null}
      </div>

      <div className="pagina-atend__tabela-caixa">
        {emergencias.length === 0 ? (
          <p className="pagina-atend__vazio">{carregando ? "Carregando..." : "Nenhum atendimento de emergência."}</p>
        ) : (
          <table className="pagina-atend__tabela">
            <caption className="pagina-atend__vazio">Atendimentos de emergência</caption>
            <thead>
              <tr>
                <th scope="col">Paciente</th>
                <th scope="col">Profissional</th>
                <th scope="col">Queixa</th>
                <th scope="col">Chegada</th>
                <th scope="col">Prioridade</th>
                <th scope="col">Status</th>
                <th scope="col">Ações</th>
              </tr>
            </thead>
            <tbody>
              {emergencias.map((e) => (
                <tr key={e.id}>
                  <td>{nomeDe(pacientes, e.pacienteId)}</td>
                  <td>{nomeDe(profissionais, e.profissionalId)}</td>
                  <td>{e.queixaPrincipal}</td>
                  <td>{formatarHora(e.dataHoraChegada)}</td>
                  <td>
                    {e.status === "CONCLUIDO" ? (
                      <span className={`pagina-atend__selo pagina-atend__selo--${e.prioridade}`}>
                        {rotulo(PRIORIDADES, e.prioridade)}
                      </span>
                    ) : (
                      <select aria-label="Prioridade" value={e.prioridade ?? ""}
                        onChange={(ev) => executar(() => emergenciasApi.classificar(e.id, ev.target.value), "Prioridade atualizada.")}>
                        <option value="" disabled>Classificar</option>
                        {Object.entries(PRIORIDADES).map(([valor, texto]) => (
                          <option key={valor} value={valor}>{texto}</option>
                        ))}
                      </select>
                    )}
                  </td>
                  <td>{rotulo(STATUS_EMERGENCIA, e.status)}</td>
                  <td>
                    <div className="pagina-atend__acoes">
                      {e.status === "AGUARDANDO_AVALIACAO" ? (
                        <button type="button" className="pagina-atend__botao pagina-atend__botao--suave"
                          onClick={() => executar(() => emergenciasApi.iniciar(e.id), "Atendimento iniciado.")}>
                          Iniciar
                        </button>
                      ) : null}
                      {e.status === "EM_ATENDIMENTO" ? (
                        <button type="button" className="pagina-atend__botao pagina-atend__botao--suave"
                          onClick={() => executar(() => emergenciasApi.concluir(e.id), "Atendimento concluído.")}>
                          Concluir
                        </button>
                      ) : null}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
