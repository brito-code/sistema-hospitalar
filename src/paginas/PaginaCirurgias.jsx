import { useCallback, useEffect, useState } from "react";
import { mensagemDeErro, procedimentosApi, salasApi } from "../servicos/api";
import { rotulo, STATUS_PROCEDIMENTO } from "../servicos/rotulos";
import "./PaginaAtendimentos.css";

const FORM_VAZIO = {
  pacienteId: "",
  profissionalId: "",
  salaId: "",
  tipoCirurgia: "",
  descricao: "",
  dataHoraAgendada: "",
  duracaoPrevistaMinutos: "",
};

function nomeDe(lista, id) {
  return lista.find((item) => item.id === id)?.nome ?? `#${id}`;
}

function formatarHora(dataHora) {
  return dataHora ? new Date(dataHora).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" }) : "—";
}

export default function PaginaCirurgias({ pacientes = [], profissionais = [], ativa = true }) {
  const [procedimentos, setProcedimentos] = useState([]);
  const [salas, setSalas] = useState([]);
  const [form, setForm] = useState(FORM_VAZIO);
  const [novaSala, setNovaSala] = useState("");
  const [aviso, setAviso] = useState(null);

  const carregar = useCallback(async () => {
    try {
      const [listaProcedimentos, listaSalas] = await Promise.all([procedimentosApi.listar(), salasApi.listar()]);
      setProcedimentos(listaProcedimentos ?? []);
      setSalas(listaSalas ?? []);
    } catch (erro) {
      setAviso({ tipo: "erro", mensagem: mensagemDeErro(erro) });
    }
  }, []);

  useEffect(() => {
    // Busca na API sempre que a aba é aberta.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    if (ativa) carregar();
  }, [ativa, carregar]);

  async function executar(acao, mensagem) {
    try {
      await acao();
      setAviso({ tipo: "sucesso", mensagem });
      await carregar();
      return true;
    } catch (erro) {
      setAviso({ tipo: "erro", mensagem: mensagemDeErro(erro) });
      return false;
    }
  }

  async function agendar(evento) {
    evento.preventDefault();
    const ok = await executar(
      () =>
        procedimentosApi.agendar({
          pacienteId: Number(form.pacienteId),
          profissionalId: Number(form.profissionalId),
          salaId: Number(form.salaId),
          tipoCirurgia: form.tipoCirurgia,
          descricao: form.descricao,
          dataHoraAgendada: form.dataHoraAgendada,
          duracaoPrevistaMinutos: form.duracaoPrevistaMinutos ? Number(form.duracaoPrevistaMinutos) : null,
        }),
      "Procedimento agendado.",
    );
    if (ok) setForm(FORM_VAZIO);
  }

  async function criarSala(evento) {
    evento.preventDefault();
    const ok = await executar(() => salasApi.criar(novaSala), "Sala cadastrada.");
    if (ok) setNovaSala("");
  }

  const campo = (nome) => ({
    value: form[nome],
    onChange: (evento) => setForm((atual) => ({ ...atual, [nome]: evento.target.value })),
  });
  const cirurgioes = profissionais.filter((p) => p.tipo === "CIRURGIAO");

  return (
    <section>
      {aviso ? (
        <p className={`pagina-atend__aviso${aviso.tipo === "erro" ? " pagina-atend__aviso--erro" : ""}`} role="status">
          {aviso.mensagem}
        </p>
      ) : null}

      <form className="pagina-atend__form" onSubmit={agendar}>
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
          Responsável
          <select required {...campo("profissionalId")}>
            <option value="">Selecione</option>
            {profissionais.map((p) => (
              <option key={p.id} value={p.id}>{p.nome}{p.tipo === "CIRURGIAO" ? "" : " (não é cirurgião)"}</option>
            ))}
          </select>
        </label>
        <label>
          Sala cirúrgica
          <select required {...campo("salaId")}>
            <option value="">Selecione</option>
            {salas.map((s) => (
              <option key={s.id} value={s.id}>{s.nome}</option>
            ))}
          </select>
        </label>
        <label>
          Tipo de cirurgia
          <input required {...campo("tipoCirurgia")} />
        </label>
        <label>
          Descrição
          <input required {...campo("descricao")} />
        </label>
        <label>
          Data e hora
          <input required type="datetime-local" {...campo("dataHoraAgendada")} />
        </label>
        <label>
          Duração prevista (min)
          <input type="number" min="1" placeholder="120" {...campo("duracaoPrevistaMinutos")} />
        </label>
        <button type="submit" className="pagina-atend__botao">Agendar procedimento</button>
      </form>
      {cirurgioes.length === 0 ? (
        <p className="pagina-atend__vazio">Cadastre um profissional do tipo cirurgião para agendar procedimentos.</p>
      ) : null}

      <div className="pagina-atend__tabela-caixa">
        {procedimentos.length === 0 ? (
          <p className="pagina-atend__vazio">Nenhum procedimento cirúrgico agendado.</p>
        ) : (
          <table className="pagina-atend__tabela">
            <caption className="pagina-atend__vazio">Procedimentos cirúrgicos</caption>
            <thead>
              <tr>
                <th scope="col">Paciente</th>
                <th scope="col">Cirurgião</th>
                <th scope="col">Procedimento</th>
                <th scope="col">Sala</th>
                <th scope="col">Data e hora</th>
                <th scope="col">Duração</th>
                <th scope="col">Status</th>
                <th scope="col">Ações</th>
              </tr>
            </thead>
            <tbody>
              {procedimentos.map((p) => (
                <tr key={p.id}>
                  <td>{nomeDe(pacientes, p.pacienteId)}</td>
                  <td>{nomeDe(profissionais, p.profissionalId)}</td>
                  <td>{p.tipoCirurgia} · {p.descricao}</td>
                  <td>{p.sala}</td>
                  <td>{formatarHora(p.dataHoraAgendada)}</td>
                  <td>{p.duracaoMinutos} min</td>
                  <td>{rotulo(STATUS_PROCEDIMENTO, p.status)}</td>
                  <td>
                    <div className="pagina-atend__acoes">
                      {p.status === "AGENDADO" ? (
                        <>
                          <button type="button" className="pagina-atend__botao pagina-atend__botao--suave"
                            onClick={() => executar(() => procedimentosApi.iniciar(p.id), "Procedimento iniciado.")}>
                            Iniciar
                          </button>
                          <button type="button" className="pagina-atend__botao pagina-atend__botao--perigo"
                            onClick={() => executar(() => procedimentosApi.cancelar(p.id), "Procedimento cancelado.")}>
                            Cancelar
                          </button>
                        </>
                      ) : null}
                      {p.status === "EM_ANDAMENTO" ? (
                        <button type="button" className="pagina-atend__botao pagina-atend__botao--suave"
                          onClick={() => executar(() => procedimentosApi.concluir(p.id), "Procedimento concluído.")}>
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

      <h2 className="pagina-atend__secao">Salas cirúrgicas</h2>
      <form className="pagina-atend__form" onSubmit={criarSala}>
        <label>
          Nome da nova sala
          <input required value={novaSala} onChange={(e) => setNovaSala(e.target.value)} />
        </label>
        <button type="submit" className="pagina-atend__botao">Cadastrar sala</button>
      </form>
      <div className="pagina-atend__tabela-caixa">
        {salas.length === 0 ? (
          <p className="pagina-atend__vazio">Nenhuma sala cadastrada.</p>
        ) : (
          <table className="pagina-atend__tabela">
            <caption className="pagina-atend__vazio">Salas</caption>
            <thead>
              <tr><th scope="col">Sala</th><th scope="col">Ações</th></tr>
            </thead>
            <tbody>
              {salas.map((s) => (
                <tr key={s.id}>
                  <td>{s.nome}</td>
                  <td>
                    <button type="button" className="pagina-atend__botao pagina-atend__botao--perigo"
                      onClick={() => executar(() => salasApi.remover(s.id), "Sala excluída.")}>
                      Excluir
                    </button>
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
