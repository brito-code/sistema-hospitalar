import { useEffect, useMemo, useRef, useState } from "react";
import DetalhesConsulta from "../componentes/consultas/DetalhesConsulta";
import FormularioConsulta from "../componentes/consultas/FormularioConsulta";
import { nomePorId } from "../componentes/consultas/formatoConsulta";
import ListaConsultas from "../componentes/consultas/ListaConsultas";
import { consultasApi, mensagemDeErro } from "../servicos/api";
import { ESPECIALIDADES, rotulo, STATUS_CONSULTA, TIPOS_CONSULTA } from "../servicos/rotulos";
import "./PaginaConsultas.css";

export default function PaginaConsultas({
  consultas = [],
  pacientes = [],
  profissionais = [],
  carregando = false,
  versao = 0,
  aoRecarregar,
}) {
  const [busca, setBusca] = useState("");
  const [filtroTipo, setFiltroTipo] = useState("");
  const [filtroStatus, setFiltroStatus] = useState("");
  const [filtroProfissional, setFiltroProfissional] = useState("");
  const [filtradasApi, setFiltradasApi] = useState({ chave: "", lista: [], erro: "" });
  const [modo, setModo] = useState(null);
  const [selecionado, setSelecionado] = useState(null);
  const [pendenteCancelamento, setPendenteCancelamento] = useState(null);
  const [cancelando, setCancelando] = useState(false);
  const [aviso, setAviso] = useState(null);
  const temporizadorAviso = useRef(null);

  useEffect(() => () => clearTimeout(temporizadorAviso.current), []);

  function mostrarAviso(mensagem, tipo = "sucesso") {
    setAviso({ mensagem, tipo });
    clearTimeout(temporizadorAviso.current);
    temporizadorAviso.current = setTimeout(() => setAviso(null), tipo === "sucesso" ? 3500 : 7000);
  }

  /*
   * Profissional e status são filtrados no servidor, pela consulta genérica
   * (GET /consultas?profissionalId=&status=). Tipo e texto livre são filtrados aqui.
   */
  const filtroServidor = Boolean(filtroProfissional || filtroStatus);
  const chaveFiltro = `${filtroProfissional}|${filtroStatus}|${versao}`;

  useEffect(() => {
    if (!filtroServidor) return undefined;
    let ativo = true;
    consultasApi
      .listar({ profissionalId: filtroProfissional, status: filtroStatus })
      .then((lista) => ativo && setFiltradasApi({ chave: chaveFiltro, lista, erro: "" }))
      .catch((erro) => ativo && setFiltradasApi({ chave: chaveFiltro, lista: [], erro: mensagemDeErro(erro) }));
    return () => {
      ativo = false;
    };
  }, [chaveFiltro, filtroProfissional, filtroServidor, filtroStatus]);

  const buscandoFiltro = filtroServidor && filtradasApi.chave !== chaveFiltro;
  const erroFiltro = filtroServidor && !buscandoFiltro ? filtradasApi.erro : "";
  const filtradas = useMemo(() => {
    const base = filtroServidor ? (buscandoFiltro ? [] : filtradasApi.lista) : consultas;
    const termo = busca.trim().toLowerCase();
    return base.filter((consulta) => {
      if (filtroTipo && consulta.tipo !== filtroTipo) return false;
      if (!termo) return true;
      const texto = [
        nomePorId(pacientes, consulta.pacienteId),
        nomePorId(profissionais, consulta.profissionalId),
        rotulo(TIPOS_CONSULTA, consulta.tipo),
        rotulo(ESPECIALIDADES, consulta.especialidade),
        rotulo(STATUS_CONSULTA, consulta.status),
        consulta.motivo,
        consulta.observacoesMedicas,
        consulta.data,
        consulta.horario,
      ]
        .join(" ")
        .toLowerCase();
      return texto.includes(termo);
    });
  }, [buscandoFiltro, busca, consultas, filtradasApi.lista, filtroServidor, filtroTipo, pacientes, profissionais]);

  function fecharPainel() {
    setModo(null);
    setSelecionado(null);
  }

  async function atualizarLista() {
    try {
      await aoRecarregar(["consultas"]);
    } catch (erro) {
      mostrarAviso(`Operação gravada, mas a agenda não foi atualizada: ${mensagemDeErro(erro)}`, "exclusao");
    }
  }

  async function agendar(dados) {
    // Conflito de horário e especialidade incompatível voltam da API e aparecem no formulário.
    await consultasApi.agendar(dados);
    mostrarAviso("Consulta agendada.");
    fecharPainel();
    await atualizarLista();
  }

  const MENSAGENS = {
    confirmar: "Consulta confirmada.",
    iniciar: "Atendimento iniciado.",
    concluir: "Consulta concluída.",
    naoCompareceu: "Não comparecimento registrado.",
    cancelar: "Consulta cancelada.",
    reagendar: "Consulta reagendada. A original ficou cancelada no histórico.",
  };

  async function executarAcao(acao, consulta, extra = {}) {
    let resultado;
    if (acao === "concluir") resultado = await consultasApi.concluir(consulta.id, extra.observacoes);
    else if (acao === "reagendar") resultado = await consultasApi.reagendar(consulta.id, extra);
    else resultado = await consultasApi[acao](consulta.id);
    mostrarAviso(MENSAGENS[acao]);
    setSelecionado(resultado);
    await atualizarLista();
    return resultado;
  }

  async function confirmarCancelamento() {
    if (!pendenteCancelamento) return;
    setCancelando(true);
    try {
      await consultasApi.cancelar(pendenteCancelamento.id);
      mostrarAviso(`Consulta de ${nomePorId(pacientes, pendenteCancelamento.pacienteId) || "paciente"} cancelada.`, "exclusao");
      await atualizarLista();
    } catch (erro) {
      mostrarAviso(`Não foi possível cancelar: ${mensagemDeErro(erro)}`, "exclusao");
    } finally {
      setPendenteCancelamento(null);
      setCancelando(false);
    }
  }

  const filtrosAtivos = Boolean(busca.trim() || filtroTipo || filtroStatus || filtroProfissional);
  const quantidade = filtrosAtivos ? filtradas.length : consultas.length;
  const rotuloQuantidade = quantidade === 1 ? "1 consulta" : `${quantidade} consultas`;
  const carregandoLista = carregando || buscandoFiltro;

  return (
    <section className="pagina-consultas">
      <div className="pagina-consultas__barra">
        <label className="pagina-consultas__busca" htmlFor="busca-consulta">
          <span>Buscar consulta</span>
          <input
            id="busca-consulta"
            type="search"
            value={busca}
            placeholder="Paciente, profissional, especialidade ou motivo"
            onChange={(evento) => setBusca(evento.target.value)}
          />
        </label>
        <label className="pagina-consultas__filtro" htmlFor="filtro-tipo">
          <span>Tipo</span>
          <select id="filtro-tipo" value={filtroTipo} onChange={(evento) => setFiltroTipo(evento.target.value)}>
            <option value="">Todos</option>
            {Object.entries(TIPOS_CONSULTA).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </label>
        <label className="pagina-consultas__filtro" htmlFor="filtro-situacao">
          <span>Status</span>
          <select id="filtro-situacao" value={filtroStatus} onChange={(evento) => setFiltroStatus(evento.target.value)}>
            <option value="">Todos</option>
            {Object.entries(STATUS_CONSULTA).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </label>
        <label className="pagina-consultas__filtro" htmlFor="filtro-profissional">
          <span>Profissional</span>
          <select
            id="filtro-profissional"
            value={filtroProfissional}
            onChange={(evento) => setFiltroProfissional(evento.target.value)}
          >
            <option value="">Todos</option>
            {profissionais.map((profissional) => (
              <option key={profissional.id} value={profissional.id}>
                {profissional.nome}
              </option>
            ))}
          </select>
        </label>
        <p className="pagina-consultas__contagem">{carregandoLista ? "Carregando..." : rotuloQuantidade}</p>
        <button type="button" className="pagina-consultas__novo" onClick={() => setModo("criar")}>
          Agendar consulta
        </button>
      </div>

      {aviso ? (
        <p
          className={
            aviso.tipo === "exclusao"
              ? "pagina-consultas__aviso pagina-consultas__aviso--exclusao"
              : "pagina-consultas__aviso"
          }
          role="status"
        >
          {aviso.mensagem}
        </p>
      ) : null}

      {erroFiltro ? (
        <p className="erro-api" role="alert">
          Não foi possível aplicar o filtro: {erroFiltro}
        </p>
      ) : null}

      {modo === "criar" ? (
        <FormularioConsulta
          pacientes={pacientes}
          profissionais={profissionais}
          aoSalvar={agendar}
          aoCancelar={fecharPainel}
        />
      ) : null}

      <ListaConsultas
        consultas={filtradas}
        pacientes={pacientes}
        profissionais={profissionais}
        carregando={carregandoLista}
        buscaAtiva={filtrosAtivos}
        aoAgendar={() => setModo("criar")}
        aoDetalhar={(consulta) => {
          setSelecionado(consulta);
          setModo("detalhar");
        }}
        aoCancelar={setPendenteCancelamento}
      />

      {modo === "detalhar" && selecionado ? (
        <DetalhesConsulta
          key={selecionado.id}
          consulta={selecionado}
          pacientes={pacientes}
          profissionais={profissionais}
          aoFechar={fecharPainel}
          aoExecutar={executarAcao}
        />
      ) : null}

      {pendenteCancelamento ? (
        <div className="pagina-consultas__confirma" role="alertdialog" aria-labelledby="confirma-cancelar-consulta">
          <div className="pagina-consultas__confirma-caixa">
            <h2 id="confirma-cancelar-consulta">Cancelar consulta</h2>
            <p>
              Confirma o cancelamento da consulta de{" "}
              <strong>{nomePorId(pacientes, pendenteCancelamento.pacienteId) || "paciente"}</strong>? Ela continua no
              histórico com status cancelada.
            </p>
            <div className="pagina-consultas__confirma-acoes">
              <button type="button" onClick={() => setPendenteCancelamento(null)} disabled={cancelando}>
                Voltar
              </button>
              <button
                type="button"
                className="pagina-consultas__excluir"
                onClick={confirmarCancelamento}
                disabled={cancelando}
              >
                {cancelando ? "Cancelando..." : "Cancelar consulta"}
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </section>
  );
}
