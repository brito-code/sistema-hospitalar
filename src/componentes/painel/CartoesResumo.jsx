import "./CartoesResumo.css";

/** Cartões do topo do painel, alimentados pelos endpoints /indicadores da API. */
export default function CartoesResumo({ totalPacientes, consultasRealizadas, ocupacaoQuartos }) {
  const porTipo = consultasRealizadas?.porTipo ?? {};
  const leitos = ocupacaoQuartos?.capacidadeTotal ?? 0;
  const leitosOcupados = ocupacaoQuartos?.leitosOcupados ?? 0;
  const taxa = leitos > 0 ? Math.round((leitosOcupados / leitos) * 100) : 0;

  const cartoes = [
    {
      id: "pacientes",
      rotulo: "Total de pacientes",
      valor: String(totalPacientes),
      nota: "Cadastrados no hospital",
    },
    {
      id: "consultas",
      rotulo: "Consultas realizadas no período",
      valor: String(consultasRealizadas?.total ?? 0),
      nota: `${porTipo.ROTINA ?? 0} de rotina · ${porTipo.ESPECIALIZADA ?? 0} especializada(s)`,
    },
    {
      id: "leitos",
      rotulo: "Leitos ocupados",
      valor: `${leitosOcupados}/${leitos}`,
      nota: `Taxa de ocupação ${taxa}%`,
    },
    {
      id: "profissionais",
      rotulo: "Quartos disponíveis / ocupados",
      valor: `${ocupacaoQuartos?.disponiveis ?? 0} / ${ocupacaoQuartos?.ocupados ?? 0}`,
      nota: `${ocupacaoQuartos?.total ?? 0} quarto(s) cadastrados`,
    },
  ];

  return (
    <section className="cartoes-resumo" aria-label="Resumo do hospital">
      {cartoes.map((cartao) => (
        <article key={cartao.id} className={`cartoes-resumo__cartao cartoes-resumo__cartao--${cartao.id}`}>
          <p>{cartao.rotulo}</p>
          <strong>{cartao.valor}</strong>
          <span>{cartao.nota}</span>
        </article>
      ))}
    </section>
  );
}
