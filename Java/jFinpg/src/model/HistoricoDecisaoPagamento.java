package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro de uma decisão de pagamento realizada pelo usuário.
 * Usado pelo motor para aprendizado de preferências.
 */
public class HistoricoDecisaoPagamento {

    private final String cliforCodigo;
    private final String cliforNome;
    private final String contaCodigo;
    private final String contaNome;
    private final ModoPagamento modo;
    private final String contaOrigemCodigo; // para complemento (transferência)
    private final String contaOrigemNome;
    private final ModoPagamento modoComplemento;
    private final LocalDate dataVencimento;
    private final LocalDateTime dataDecisao;
    private final EstrategiaExecucao estrategia;
    private final double scoreConfianca;

    public HistoricoDecisaoPagamento(
            String cliforCodigo, String cliforNome,
            String contaCodigo, String contaNome,
            ModoPagamento modo,
            String contaOrigemCodigo, String contaOrigemNome,
            ModoPagamento modoComplemento,
            LocalDate dataVencimento,
            EstrategiaExecucao estrategia,
            double scoreConfianca) {
        this.cliforCodigo = cliforCodigo;
        this.cliforNome = cliforNome;
        this.contaCodigo = contaCodigo;
        this.contaNome = contaNome;
        this.modo = modo;
        this.contaOrigemCodigo = contaOrigemCodigo;
        this.contaOrigemNome = contaOrigemNome;
        this.modoComplemento = modoComplemento;
        this.dataVencimento = dataVencimento;
        this.dataDecisao = LocalDateTime.now();
        this.estrategia = estrategia;
        this.scoreConfianca = scoreConfianca;
    }

    // Getters
    public String getCliforCodigo() { return cliforCodigo; }
    public String getCliforNome() { return cliforNome; }
    public String getContaCodigo() { return contaCodigo; }
    public String getContaNome() { return contaNome; }
    public ModoPagamento getModo() { return modo; }
    public String getContaOrigemCodigo() { return contaOrigemCodigo; }
    public String getContaOrigemNome() { return contaOrigemNome; }
    public ModoPagamento getModoComplemento() { return modoComplemento; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public LocalDateTime getDataDecisao() { return dataDecisao; }
    public EstrategiaExecucao getEstrategia() { return estrategia; }
    public double getScoreConfianca() { return scoreConfianca; }

    /** Chave para preferência de fornecedor: "clifor|conta|modo" */
    public String getChavePreferenciaFornecedor() {
        return cliforCodigo + "|" + contaCodigo + "|" + (modo != null ? modo.getCodigo() : "");
    }

    /** Chave para preferência de complemento: "contaOrigem|contaDestino|modo" */
    public String getChavePreferenciaComplemento() {
        if (contaOrigemCodigo == null || contaOrigemCodigo.isBlank()) return "";
        return contaOrigemCodigo + "|" + contaCodigo + "|" + (modoComplemento != null ? modoComplemento.getCodigo() : "");
    }

    @Override
    public String toString() {
        return String.format("%s -> %s (%s) | Estrat: %s | Score: %.2f",
            cliforNome, contaNome, modo, estrategia.getNomeCurto(), scoreConfianca);
    }
}