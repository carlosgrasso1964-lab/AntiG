package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Representa uma sugestão de liquidação para um título a pagar.
 * Contém todos os dados necessários para exibição na aba "sugestões Inteligentes".
 */
public class SugestaoLiquidacao {

    // Dados do título
    private final int idMov;
    private final String documento;
    private final String descricao;
    private final BigDecimal valorTitulo;
    private final LocalDate dtVencimento;
    private final String cliforCodigo;
    private final String cliforNome;
    private final String recursoCodigo;
    private final String recursoNome;

    // decisão inteligente (preenchida pelo motor)
    private String contaPreferencialId = "";
    private String contaPreferencialNome = "";
    private BigDecimal saldoContaPreferencial = BigDecimal.ZERO;
    private ModoPagamento modoPreferencial = ModoPagamento.PIX;
    private boolean ehPreferenciaAprendida = false;
    private int vezesUsadaHistorico = 0;

    private String contaPagadoraId = "";
    private String contaPagadoraNome = "";
    private ModoPagamento modoPagamento = ModoPagamento.PIX;
    private BigDecimal valorPagoNaConta = BigDecimal.ZERO;

    private String contaComplementoId = "";
    private String contaComplementoNome = "";
    private ModoPagamento modoComplemento = ModoPagamento.PIX;
    private BigDecimal valorComplemento = BigDecimal.ZERO;

    private EstrategiaExecucao estrategia = EstrategiaExecucao.SEM_CONTA_PREFERENCIAL;
    private double scoreConfianca = 0.0;
    private String justificativa = "";

    public SugestaoLiquidacao(int idMov, String documento, String descricao, BigDecimal valorTitulo,
            LocalDate dtVencimento, String cliforCodigo, String cliforNome,
            String recursoCodigo, String recursoNome) {
        this.idMov = idMov;
        this.documento = documento;
        this.descricao = descricao;
        this.valorTitulo = valorTitulo != null ? valorTitulo : BigDecimal.ZERO;
        this.dtVencimento = dtVencimento;
        this.cliforCodigo = cliforCodigo;
        this.cliforNome = cliforNome;
        this.recursoCodigo = recursoCodigo;
        this.recursoNome = recursoNome;
    }

    // Getters dos dados do título
    public int getIdMov() { return idMov; }
    public String getDocumento() { return documento; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValorTitulo() { return valorTitulo; }
    public LocalDate getDtVencimento() { return dtVencimento; }
    public String getCliforCodigo() { return cliforCodigo; }
    public String getCliforNome() { return cliforNome; }
    public String getRecursoCodigo() { return recursoCodigo; }
    public String getRecursoNome() { return recursoNome; }

    // Getters/Setters da decisão inteligente
    public String getContaPreferencialId() { return contaPreferencialId; }
    public void setContaPreferencialId(String contaPreferencialId) { this.contaPreferencialId = contaPreferencialId; }

    public String getContaPreferencialNome() { return contaPreferencialNome; }
    public void setContaPreferencialNome(String contaPreferencialNome) { this.contaPreferencialNome = contaPreferencialNome; }

    public BigDecimal getSaldoContaPreferencial() { return saldoContaPreferencial; }
    public void setSaldoContaPreferencial(BigDecimal saldoContaPreferencial) { this.saldoContaPreferencial = saldoContaPreferencial; }

    public ModoPagamento getModoPreferencial() { return modoPreferencial; }
    public void setModoPreferencial(ModoPagamento modoPreferencial) { this.modoPreferencial = modoPreferencial; }

    public boolean isEhPreferenciaAprendida() { return ehPreferenciaAprendida; }
    public void setEhPreferenciaAprendida(boolean ehPreferenciaAprendida) { this.ehPreferenciaAprendida = ehPreferenciaAprendida; }

    public int getVezesUsadaHistorico() { return vezesUsadaHistorico; }
    public void setVezesUsadaHistorico(int vezesUsadaHistorico) { this.vezesUsadaHistorico = vezesUsadaHistorico; }

    public String getContaPagadoraId() { return contaPagadoraId; }
    public void setContaPagadoraId(String contaPagadoraId) { this.contaPagadoraId = contaPagadoraId; }

    public String getContaPagadoraNome() { return contaPagadoraNome; }
    public void setContaPagadoraNome(String contaPagadoraNome) { this.contaPagadoraNome = contaPagadoraNome; }

    public ModoPagamento getModoPagamento() { return modoPagamento; }
    public void setModoPagamento(ModoPagamento modoPagamento) { this.modoPagamento = modoPagamento; }

    public BigDecimal getValorPagoNaConta() { return valorPagoNaConta; }
    public void setValorPagoNaConta(BigDecimal valorPagoNaConta) { this.valorPagoNaConta = valorPagoNaConta; }

    public String getContaComplementoId() { return contaComplementoId; }
    public void setContaComplementoId(String contaComplementoId) { this.contaComplementoId = contaComplementoId; }

    public String getContaComplementoNome() { return contaComplementoNome; }
    public void setContaComplementoNome(String contaComplementoNome) { this.contaComplementoNome = contaComplementoNome; }

    public ModoPagamento getModoComplemento() { return modoComplemento; }
    public void setModoComplemento(ModoPagamento modoComplemento) { this.modoComplemento = modoComplemento; }

    public BigDecimal getValorComplemento() { return valorComplemento; }
    public void setValorComplemento(BigDecimal valorComplemento) { this.valorComplemento = valorComplemento; }

    public EstrategiaExecucao getEstrategia() { return estrategia; }
    public void setEstrategia(EstrategiaExecucao estrategia) { this.estrategia = estrategia; }

    public double getScoreConfianca() { return scoreConfianca; }
    public void setScoreConfianca(double scoreConfianca) { this.scoreConfianca = scoreConfianca; }

    public String getJustificativa() { return justificativa; }
    public void setJustificativa(String justificativa) { this.justificativa = justificativa; }

    /** Retorna true se há complemento (transferência entre contas) */
    public boolean temComplemento() {
        return valorComplemento != null && valorComplemento.compareTo(BigDecimal.ZERO) > 0;
    }

    /** Retorna true se a sugestão tem alerta (saldo insuficiente total) */
    public boolean isAlerta() {
        return estrategia == EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | Estrat: %s | Score: %.0f%%",
            documento, descricao, valorTitulo, estrategia.getNomeCurto(), scoreConfianca * 100);
    }
}