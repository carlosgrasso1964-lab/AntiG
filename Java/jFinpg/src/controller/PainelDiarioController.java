package controller;

import model.ContaSaldo;
import model.EstrategiaExecucao;
import model.HistoricoDecisaoPagamento;
import model.ModoPagamento;
import model.SugestaoLiquidacao;
import utilitarios.Conexao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Controller respons·vel por gerar o Painel Di·rio de posiÁ„o financeira com
 * an·lise de Fluxo de Caixa Futuro.
 */
public class PainelDiarioController {

    private static final DateTimeFormatter FMT_DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Conexao conexao = new Conexao();
    private MotorSugestaoPainelDiario motorSugestao;

    private MotorSugestaoPainelDiario getMotorSugestao() {
        if (motorSugestao == null) {
            try {
                motorSugestao = new MotorSugestaoPainelDiario();
            } catch (SQLException | ClassNotFoundException e) {
                throw new RuntimeException("Erro ao inicializar MotorSugestaoPainelDiario", e);
            }
        }
        return motorSugestao;
    }

    public static class MovimentoSimples {

        public String descricao;
        public BigDecimal valor;

        public MovimentoSimples(String descricao, BigDecimal valor) {
            this.descricao = descricao;
            this.valor = valor;
        }
    }

    public static class RelatorioPainel {

        public BigDecimal saldoInicial = BigDecimal.ZERO;
        public List<MovimentoSimples> entradas = new ArrayList<>();
        public List<MovimentoSimples> saidas = new ArrayList<>();
        public BigDecimal saldoFinalDia = BigDecimal.ZERO;
        public BigDecimal reserva = new BigDecimal("0.00"); //Aqui defino o valor default para reserva
        public BigDecimal sugestaoAplicar = BigDecimal.ZERO;
        public BigDecimal sugestaoResgate = BigDecimal.ZERO;
        public BigDecimal saldoPoupanca = BigDecimal.ZERO;
        public String alerta = "";
        public BigDecimal menorSaldoProjetado = BigDecimal.ZERO;
        public String dataMenorSaldo = "";
        public BigDecimal sugestaoSeguraAplicar = BigDecimal.ZERO;

        public BigDecimal totalEntradas() {
            BigDecimal total = BigDecimal.ZERO;
            for (MovimentoSimples m : entradas) {
                total = total.add(m.valor);
            }
            return total;
        }

        public BigDecimal totalSaidas() {
            BigDecimal total = BigDecimal.ZERO;
            for (MovimentoSimples m : saidas) {
                total = total.add(m.valor);
            }
            return total;
        }
    }

    public static RelatorioPainel gerarRelatorio(Date data, BigDecimal valorReserva) {
        RelatorioPainel rel = new RelatorioPainel();
        // Atribua o valor recebido ‡ reserva do relatÛrio
        if (valorReserva != null) {
            rel.reserva = valorReserva;
        }
        @SuppressWarnings("deprecation")
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String dataStr = sdf.format(data);
        Conexao conexao = new Conexao();
        try (Connection con = conexao.faz_conexao()) {
            if (con == null) {
                rel.alerta = "Erro ao conectar no banco de dados";
                return rel;
            }

            String sqlSaldo = "SELECT COALESCE(SUM(saldos),0) FROM vsaldos WHERE conta IN ('Bancos', 'Caixa')";
            try (PreparedStatement stmt = con.prepareStatement(sqlSaldo); ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    rel.saldoInicial = rs.getBigDecimal(1);
                    if (rel.saldoInicial == null) {
                        rel.saldoInicial = BigDecimal.ZERO;
                    }
                }
            }

            String sqlEntradas = "SELECT descr, valor FROM view_movimento WHERE dtvcto <= ? AND nome_c = 'Contas ‡ Receber' AND (dtapr IS NULL)";
            try (PreparedStatement stmt = con.prepareStatement(sqlEntradas)) {
                stmt.setDate(1, java.sql.Date.valueOf(dataStr));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        rel.entradas.add(new MovimentoSimples(rs.getString(1), rs.getBigDecimal(2)));
                    }
                }
            }

            String sqlSaidas = """
                SELECT descr, valor
                FROM view_movimento
                WHERE dtvcto <= ?
                  AND (
                      (nome_c = 'Contas ‡ Pagar' AND dtapr IS NULL)
                      OR
                      (recurso = '0079' OR vrecurso = '2.001.003')
                  )
                  AND statusmov NOT IN ('PG', 'TD', 'SI')
                ORDER BY dtvcto ASC
                """;

            try (PreparedStatement stmt = con.prepareStatement(sqlSaidas)) {
                stmt.setDate(1, java.sql.Date.valueOf(dataStr));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        rel.saidas.add(new MovimentoSimples(rs.getString(1), rs.getBigDecimal(2)));
                    }
                }
            }

            String sqlPoup = "SELECT COALESCE(SUM(saldos),0) FROM vsaldos WHERE conta = 'Conta PoupanÁa'";
            try (PreparedStatement stmt = con.prepareStatement(sqlPoup); ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    rel.saldoPoupanca = rs.getBigDecimal(1);
                    if (rel.saldoPoupanca == null) {
                        rel.saldoPoupanca = BigDecimal.ZERO;
                    }
                }
            }

            rel.saldoFinalDia = rel.saldoInicial.add(rel.totalEntradas()).add(rel.totalSaidas());

            BigDecimal saldoAcumulado = rel.saldoFinalDia;
            rel.menorSaldoProjetado = saldoAcumulado;
            rel.dataMenorSaldo = dataStr;

            String sqlFuturo = "SELECT dtvcto, COALESCE(SUM(valor),0) as total_dia FROM view_movimento "
                    + "WHERE dtvcto > ? AND (dtapr IS NULL) "
                    + "GROUP BY dtvcto ORDER BY dtvcto ASC LIMIT 120";
            try (PreparedStatement stmt = con.prepareStatement(sqlFuturo)) {
                stmt.setDate(1, java.sql.Date.valueOf(dataStr));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal movDia = rs.getBigDecimal("total_dia");
                        saldoAcumulado = saldoAcumulado.add(movDia);

                        if (saldoAcumulado.compareTo(rel.menorSaldoProjetado) < 0) {
                            rel.menorSaldoProjetado = saldoAcumulado;
                            rel.dataMenorSaldo = rs.getString("dtvcto");
                        }
                    }
                }
            }

            if (rel.saldoFinalDia.compareTo(BigDecimal.ZERO) > 0) {
                if (rel.saldoFinalDia.compareTo(rel.reserva) > 0) {
                    rel.sugestaoAplicar = rel.saldoFinalDia.subtract(rel.reserva);
                }

                BigDecimal margemNecessaria = BigDecimal.ZERO;
                if (rel.menorSaldoProjetado.compareTo(rel.saldoFinalDia) < 0) {
                    margemNecessaria = rel.saldoFinalDia.subtract(rel.menorSaldoProjetado);
                }

                BigDecimal totalRetencao = rel.reserva.add(margemNecessaria);
                if (rel.saldoFinalDia.compareTo(totalRetencao) > 0) {
                    rel.sugestaoSeguraAplicar = rel.saldoFinalDia.subtract(totalRetencao);
                } else {
                    rel.sugestaoSeguraAplicar = BigDecimal.ZERO;
                }

                if (rel.menorSaldoProjetado.compareTo(BigDecimal.ZERO) < 0) {
                    rel.alerta = "Fluxo futuro indica queda para " + rel.menorSaldoProjetado + " em " + rel.dataMenorSaldo;
                } else if (rel.sugestaoSeguraAplicar.compareTo(BigDecimal.ZERO) == 0) {
                    rel.alerta = "Saldo projeto futuro requer toda a margem.";
                } else {
                    rel.alerta = "Aplicar em PoupanÁa: " + nf.format(rel.sugestaoSeguraAplicar);
                }
            } else {
                rel.sugestaoResgate = rel.saldoFinalDia.abs();
                if (rel.sugestaoResgate.compareTo(rel.saldoPoupanca) > 0) {
                    rel.alerta = "SALDO INSUFICIENTE NA POUPAN«A! sugest„o: Tomar EmprÈstimo.";
                }
            }

        } catch (Exception e) {
            rel.alerta = "Erro ao gerar relatÛrio: " + e.getMessage();
        }

        return rel;
    }

    public static String gerarRelatorioTexto(Date data, BigDecimal valorReserva) {
        RelatorioPainel rel = gerarRelatorio(data, valorReserva);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        StringBuilder sb = new StringBuilder();

        @SuppressWarnings("deprecation")
        java.text.NumberFormat nf = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("pt", "BR"));

        sb.append("üìä *Painel Di·rio - ").append(sdf.format(data)).append("*\n\n");
        sb.append("üí∞ *Saldos e Totais*\n");
        sb.append("Saldo Inicial: ").append(nf.format(rel.saldoInicial)).append("\n");
        sb.append("Total Entradas: ").append(nf.format(rel.totalEntradas())).append("\n");
        sb.append("Total SaÌdas: ").append(nf.format(rel.totalSaidas().negate())).append("\n");
        sb.append("Saldo Final do Dia: ").append(nf.format(rel.saldoFinalDia)).append("\n");
        sb.append("Saldo PoupanÁa: ").append(nf.format(rel.saldoPoupanca)).append("\n\n");

        sb.append("üí° *sugestıes*\n");
        sb.append("sugest„o Aplicar: ").append(nf.format(rel.sugestaoAplicar)).append("\n");
        sb.append("sugest„o Segura: ").append(nf.format(rel.sugestaoSeguraAplicar)).append("\n");

        if (rel.alerta != null && !rel.alerta.isEmpty()) {
            sb.append("\n‚ö†Ô∏è *Alerta*: ").append(rel.alerta).append("\n");
        } else {
            sb.append("\n‚úÖ *Alerta*: Nenhum\n");
        }

        if (!rel.entradas.isEmpty()) {
            sb.append("\nüì• *Entradas do Dia*\n");
            for (MovimentoSimples m : rel.entradas) {
                sb.append("- ").append(m.descricao).append(": ").append(nf.format(m.valor)).append("\n");
            }
        }

        if (!rel.saidas.isEmpty()) {
            sb.append("\nüì§ *SaÌdas do Dia*\n");
            for (MovimentoSimples m : rel.saidas) {
                sb.append("- ").append(m.descricao).append(": ").append(nf.format(m.valor)).append("\n");
            }
        }

        return sb.toString();
    }

    /**
     * Gera sugestıes inteligentes de liquidaÁ„o para o Painel Di·rio.
     * Usa o MotorSugestaoPainelDiario para analisar saldos, histÛrico e gerar recomendaÁıes.
     *
     * @param dataReferencia Data para a qual gerar as sugestıes
     * @return Lista de SugestaoLiquidacao ordenadas por prioridade
     */
    public List<SugestaoLiquidacao> gerarSugestoesInteligentes(LocalDate dataReferencia) {
        try {
            return getMotorSugestao().gerarSugestoesDoDia(dataReferencia);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
         * Registra uma decis„o de pagamento efetivada pelo usu·rio.
         * Atualiza o aprendizado do motor para futuras sugestıes.
         *
         * @param sugestao sugest„o que foi autorizada
         * @param usuario Nome do usu·rio que autorizou
         */
        public void registrarDecisaoPagamento(SugestaoLiquidacao sugestao, String usuario) {
            if (sugestao == null) return;

            HistoricoDecisaoPagamento decisao = new HistoricoDecisaoPagamento(
                    sugestao.getCliforCodigo(),
                    sugestao.getCliforNome(),
                    sugestao.getContaPagadoraId(),
                    sugestao.getContaPagadoraNome(),
                    sugestao.getModoPagamento(),
                    sugestao.getContaComplementoId(),
                    sugestao.getContaComplementoNome(),
                    sugestao.getModoComplemento(),
                    sugestao.getDtVencimento(),
                    sugestao.getEstrategia(),
                    sugestao.getScoreConfianca()
            );

            getMotorSugestao().registrarDecisao(decisao);
        }

    /**
     * ForÁa recarregamento do histÛrico de decisıes (apÛs importaÁ„o de dados, etc).
     */
    public void recarregarHistoricoMotor() {
        getMotorSugestao().invalidarCacheHistorico();
    }

    /**
         * Retorna resumo textual das preferÍncias aprendidas pelo motor.
         */
        public String getResumoPreferenciasMotor() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== RESUMO DE PREFER NCIAS APRENDIDAS ===\n");
            List<HistoricoDecisaoPagamento> historico = getMotorSugestao().getHistoricoDecisoes();
            sb.append("Total de decisıes no histÛrico: ").append(historico.size()).append("\n\n");

            if (!historico.isEmpty()) {
                sb.append("⁄ltimas decisıes:\n");
                for (int i = 0; i < Math.min(10, historico.size()); i++) {
                    HistoricoDecisaoPagamento h = historico.get(i);
                    sb.append(String.format("  %s | %s | %s | %s | score=%.2f\n",
                            h.getDataDecisao().format(FMT_DATA_BR),
                            h.getCliforNome(),
                            h.getContaNome(),
                            h.getModo(),
                            h.getScoreConfianca()));
                }
            } else {
                sb.append("Nenhuma decis„o registrada ainda.\n");
            }

            return sb.toString();
        }
    }