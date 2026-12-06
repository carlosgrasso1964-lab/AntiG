package controller;

import model.ContaSaldo;
import model.EstrategiaExecucao;
import model.HistoricoDecisaoPagamento;
import model.ModoPagamento;
import model.Recursos;
import model.SugestaoLiquidacao;
import utilitarios.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PainelDiarioController {

    private static final Logger LOG = Logger.getLogger(PainelDiarioController.class.getName());
    private static final NumberFormat NF_BR = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));

    private static MotorSugestaoPainelDiario motorSugestoes = null;

    private static synchronized MotorSugestaoPainelDiario getMotorSugestoes() {
        if (motorSugestoes == null) {
            try {
                motorSugestoes = new MotorSugestaoPainelDiario();
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Erro ao inicializar MotorSugestaoPainelDiario", e);
                throw new RuntimeException("Falha ao inicializar motor de sugestoes: " + e.getMessage(), e);
            }
        }
        return motorSugestoes;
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
        public BigDecimal reserva = new BigDecimal("0.00");
        public BigDecimal sugestaoAplicar = BigDecimal.ZERO;
        public BigDecimal sugestaoResgate = BigDecimal.ZERO;
        public BigDecimal saldoPoupanca = BigDecimal.ZERO;
        public String alerta = "";
        public BigDecimal menorSaldoProjetado = BigDecimal.ZERO;
        public String dataMenorSaldo = "";
        public BigDecimal sugestaoSeguraAplicar = BigDecimal.ZERO;

        public BigDecimal totalEntradas() {
            BigDecimal total = BigDecimal.ZERO;
            for (MovimentoSimples m : entradas) total = total.add(m.valor);
            return total;
        }
        public BigDecimal totalSaidas() {
            BigDecimal total = BigDecimal.ZERO;
            for (MovimentoSimples m : saidas) total = total.add(m.valor);
            return total;
        }
    }

    public static RelatorioPainel gerarRelatorio(Date data, BigDecimal valorReserva) {
        RelatorioPainel rel = new RelatorioPainel();
        if (valorReserva != null) rel.reserva = valorReserva;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String dataStr = sdf.format(data);
        try (Connection con = Conexao.faz_conexao();) {
            if (con == null) { rel.alerta = "Erro ao conectar no banco de dados"; return rel; }
            String sqlSaldo = "SELECT SUM(saldos) FROM vsaldos WHERE conta IN ('Bancos', 'Caixa')";
            try (PreparedStatement stmt = con.prepareStatement(sqlSaldo); ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) { rel.saldoInicial = rs.getBigDecimal(1); if (rel.saldoInicial == null) rel.saldoInicial = BigDecimal.ZERO; }
            }
            String sqlEntradas = "SELECT Descr, Valor FROM view_movimento WHERE dtVcto <= ? AND nome_C = 'Contas a Receber' AND dtApr IS NULL";
            try (PreparedStatement stmt = con.prepareStatement(sqlEntradas)) {
                stmt.setString(1, dataStr);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) rel.entradas.add(new MovimentoSimples(rs.getString("Descr"), rs.getBigDecimal("Valor")));
                }
            }
            String sqlSaidas = "SELECT Descr, Valor FROM view_movimento WHERE dtVcto <= ? AND ((nome_C = 'Contas a Pagar' AND dtApr IS NULL) OR (recurso = '0079' OR vrecurso = '2.001.003')) AND statusMov NOT IN ('PG', 'TD', 'SI') ORDER BY dtVcto ASC";
            try (PreparedStatement stmt = con.prepareStatement(sqlSaidas)) {
                stmt.setString(1, dataStr);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) rel.saidas.add(new MovimentoSimples(rs.getString("Descr"), rs.getBigDecimal("Valor")));
                }
            }
            String sqlPoup = "SELECT SUM(saldos) FROM vsaldos WHERE conta = 'Conta Poupanca'";
            try (PreparedStatement stmt = con.prepareStatement(sqlPoup); ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) { rel.saldoPoupanca = rs.getBigDecimal(1); if (rel.saldoPoupanca == null) rel.saldoPoupanca = BigDecimal.ZERO; }
            }
            rel.saldoFinalDia = rel.saldoInicial.add(rel.totalEntradas()).add(rel.totalSaidas());
            BigDecimal saldoAcumulado = rel.saldoFinalDia;
            rel.menorSaldoProjetado = saldoAcumulado;
            rel.dataMenorSaldo = dataStr;
            String sqlFuturo = "SELECT dtVcto, SUM(Valor) as total_dia FROM view_movimento WHERE dtVcto > ? AND dtApr IS NULL GROUP BY dtVcto ORDER BY dtVcto ASC LIMIT 120";
            try (PreparedStatement stmt = con.prepareStatement(sqlFuturo)) {
                stmt.setString(1, dataStr);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal movDia = rs.getBigDecimal("total_dia");
                        saldoAcumulado = saldoAcumulado.add(movDia);
                        if (saldoAcumulado.compareTo(rel.menorSaldoProjetado) < 0) {
                            rel.menorSaldoProjetado = saldoAcumulado;
                            rel.dataMenorSaldo = rs.getString("dtVcto");
                        }
                    }
                }
            }
            if (rel.saldoFinalDia.compareTo(BigDecimal.ZERO) > 0) {
                if (rel.saldoFinalDia.compareTo(rel.reserva) > 0) rel.sugestaoAplicar = rel.saldoFinalDia.subtract(rel.reserva);
                BigDecimal margemNecessaria = BigDecimal.ZERO;
                if (rel.menorSaldoProjetado.compareTo(rel.saldoFinalDia) < 0) margemNecessaria = rel.saldoFinalDia.subtract(rel.menorSaldoProjetado);
                BigDecimal totalRetencao = rel.reserva.add(margemNecessaria);
                if (rel.saldoFinalDia.compareTo(totalRetencao) > 0) rel.sugestaoSeguraAplicar = rel.saldoFinalDia.subtract(totalRetencao);
                if (rel.menorSaldoProjetado.compareTo(BigDecimal.ZERO) < 0) rel.alerta = "Fluxo futuro indica queda para " + NF_BR.format(rel.menorSaldoProjetado) + " em " + rel.dataMenorSaldo;
                else if (rel.sugestaoSeguraAplicar.compareTo(BigDecimal.ZERO) == 0) rel.alerta = "Saldo projetado futuro requer toda a margem.";
                else rel.alerta = "Aplicar em poupanca: " + NF_BR.format(rel.sugestaoSeguraAplicar);
            } else {
                rel.sugestaoResgate = rel.saldoFinalDia.abs();
                if (rel.sugestaoResgate.compareTo(rel.saldoPoupanca) > 0) rel.alerta = "SALDO INSUFICIENTE NA POUPANCA! Sugestao: Tomar Emprestimo.";
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Erro ao gerar relatorio classico", e);
            rel.alerta = "Erro ao gerar relatorio: " + e.getMessage();
        }
        return rel;
    }

    public static List<SugestaoLiquidacao> gerarSugestoesInteligentes(LocalDate dataReferencia) {
        try { return getMotorSugestoes().gerarSugestoesDoDia(dataReferencia); }
        catch (Exception e) {
            LOG.log(Level.SEVERE, "Erro ao gerar sugestoes inteligentes", e);
            List<SugestaoLiquidacao> erro = new ArrayList<>();
            SugestaoLiquidacao s = new SugestaoLiquidacao();
            s.setEstrategia(EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL);
            s.setJustificativa("Erro ao carregar motor de sugestoes: " + e.getMessage());
            erro.add(s);
            return erro;
        }
    }
    public static List<SugestaoLiquidacao> gerarSugestoesInteligentesHoje() { return gerarSugestoesInteligentes(LocalDate.now()); }
    public static List<SugestaoLiquidacao> gerarSugestoesInteligentes(Date data) {
        if (data == null) return gerarSugestoesInteligentesHoje();
        LocalDate localDate = data.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return gerarSugestoesInteligentes(localDate);
    }
    public static void registrarDecisaoEfetivada(SugestaoLiquidacao sugestao, String usuario) {
        try { getMotorSugestoes().registrarDecisaoEfetivada(sugestao, usuario); }
        catch (Exception e) { LOG.log(Level.WARNING, "Erro ao registrar decisao", e); }
    }
    public static void recarregarHistoricoSugestoes() {
        try { getMotorSugestao().recarregarHistorico(); }
        catch (Exception e) { LOG.log(Level.WARNING, "Erro ao recarregar historico", e); }
    }
    private static MotorSugestaoPainelDiario getMotorSugestao() { return getMotorSugestoes(); }
    public static String getResumoPreferenciasAprendidas() {
        try { return getMotorSugestoes().getResumoPreferencias(); }
        catch (Exception e) { return "Erro ao obter resumo: " + e.getMessage(); }
    }
    public static String formatarMoeda(BigDecimal valor) { if (valor == null) return "R$ 0,00"; return NF_BR.format(valor); }
    public static String formatarMoeda(double valor) { return NF_BR.format(valor); }
}