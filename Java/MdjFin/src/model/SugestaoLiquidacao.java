package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representa uma sugestàƒàƒÃ‚Â‚à‚Ã‚Â£o inteligente de liquidaàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o para um tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo a pagar no Painel DiàƒàƒÃ‚Â‚à‚Ã‚Â¡rio.
 * ContàƒàƒÃ‚Â‚à‚Ã‚Â©m a estratàƒàƒÃ‚Â‚à‚Ã‚Â©gia recomendada, contas envolvidas, valores, justificativa e status de autorizaàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o.
 *
 * @author Carlos (Hermes)
 */
public class SugestaoLiquidacao {
    // IdentificaàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o do tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo original
    private int idMovimento;
    private String documento;
    private String descricao;
    private double valorTitulo;
    private LocalDate dtVencimento;
    private String cliforCodigo;
    private String cliforNome;

    // Conta preferencial do tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo (definida no cadastro ou aprendida)
    private String contaPreferencialId;
    private String contaPreferencialNome;
    private double saldoContaPreferencial;
    private ModoPagamento modoPreferencial;

    // Conta que efetivamente pagaràƒàƒÃ‚Â‚à‚Ã‚Â¡ (pode ser diferente da preferencial)
    private String contaPagadoraId;
    private String contaPagadoraNome;
    private double saldoContaPagadora;
    private ModoPagamento modoEfetivo;

    // Conta de complemento (se houver transferàƒàƒÃ‚Â‚à‚Ã‚Âªncia)
    private String contaComplementoId;
    private String contaComplementoNome;
    private double valorComplemento;
    private ModoPagamento modoComplemento;

    // EstratàƒàƒÃ‚Â‚à‚Ã‚Â©gia e decisàƒàƒÃ‚Â‚à‚Ã‚Â£o
    private EstrategiaExecucao estrategia;
    private String justificativa;
    private boolean autorizado = false;
    private LocalDateTime dataAutorizacao;
    private String usuarioAutorizador;

    // Metadados de aprendizado
    private boolean ehPreferenciaAprendida = false;
    private int vezesUsadaHistorico = 0;
    private double scoreConfianca = 0.0; // 0.0 a 1.0

    // Construtor padràƒàƒÃ‚Â‚à‚Ã‚Â£o
    public SugestaoLiquidacao() {
    }

    // Construtor principal para tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo a pagar
    public SugestaoLiquidacao(int idMovimento, String documento, String descricao,
                               double valorTitulo, LocalDate dtVencimento,
                               String cliforCodigo, String cliforNome) {
        this.idMovimento = idMovimento;
        this.documento = documento;
        this.descricao = descricao;
        this.valorTitulo = valorTitulo;
        this.dtVencimento = dtVencimento;
        this.cliforCodigo = cliforCodigo;
        this.cliforNome = cliforNome;
    }

    // Getters e Setters
    public int getIdMovimento() {
        return idMovimento;
    }

    public void setIdMovimento(int idMovimento) {
        this.idMovimento = idMovimento;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public double getValorTitulo() {
        return valorTitulo;
    }

    public void setValorTitulo(double valorTitulo) {
        this.valorTitulo = valorTitulo;
    }

    public LocalDate getDtVencimento() {
        return dtVencimento;
    }

    public void setDtVencimento(LocalDate dtVencimento) {
        this.dtVencimento = dtVencimento;
    }

    public String getCliforCodigo() {
        return cliforCodigo;
    }

    public void setCliforCodigo(String cliforCodigo) {
        this.cliforCodigo = cliforCodigo;
    }

    public String getCliforNome() {
        return cliforNome;
    }

    public void setCliforNome(String cliforNome) {
        this.cliforNome = cliforNome;
    }

    public String getContaPreferencialId() {
        return contaPreferencialId;
    }

    public void setContaPreferencialId(String contaPreferencialId) {
        this.contaPreferencialId = contaPreferencialId;
    }

    public String getContaPreferencialNome() {
        return contaPreferencialNome;
    }

    public void setContaPreferencialNome(String contaPreferencialNome) {
        this.contaPreferencialNome = contaPreferencialNome;
    }

    public double getSaldoContaPreferencial() {
        return saldoContaPreferencial;
    }

    public void setSaldoContaPreferencial(double saldoContaPreferencial) {
        this.saldoContaPreferencial = saldoContaPreferencial;
    }

    public ModoPagamento getModoPreferencial() {
        return modoPreferencial;
    }

    public void setModoPreferencial(ModoPagamento modoPreferencial) {
        this.modoPreferencial = modoPreferencial;
    }

    public String getContaPagadoraId() {
        return contaPagadoraId;
    }

    public void setContaPagadoraId(String contaPagadoraId) {
        this.contaPagadoraId = contaPagadoraId;
    }

    public String getContaPagadoraNome() {
        return contaPagadoraNome;
    }

    public void setContaPagadoraNome(String contaPagadoraNome) {
        this.contaPagadoraNome = contaPagadoraNome;
    }

    public double getSaldoContaPagadora() {
        return saldoContaPagadora;
    }

    public void setSaldoContaPagadora(double saldoContaPagadora) {
        this.saldoContaPagadora = saldoContaPagadora;
    }

    public ModoPagamento getModoEfetivo() {
        return modoEfetivo;
    }

    public void setModoEfetivo(ModoPagamento modoEfetivo) {
        this.modoEfetivo = modoEfetivo;
    }

    public String getContaComplementoId() {
        return contaComplementoId;
    }

    public void setContaComplementoId(String contaComplementoId) {
        this.contaComplementoId = contaComplementoId;
    }

    public String getContaComplementoNome() {
        return contaComplementoNome;
    }

    public void setContaComplementoNome(String contaComplementoNome) {
        this.contaComplementoNome = contaComplementoNome;
    }

    public double getValorComplemento() {
        return valorComplemento;
    }

    public void setValorComplemento(double valorComplemento) {
        this.valorComplemento = valorComplemento;
    }

    public ModoPagamento getModoComplemento() {
        return modoComplemento;
    }

    public void setModoComplemento(ModoPagamento modoComplemento) {
        this.modoComplemento = modoComplemento;
    }

    public EstrategiaExecucao getEstrategia() {
        return estrategia;
    }

    public void setEstrategia(EstrategiaExecucao estrategia) {
        this.estrategia = estrategia;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public void setJustificativa(String justificativa) {
        this.justificativa = justificativa;
    }

    public boolean isAutorizado() {
        return autorizado;
    }

    public void setAutorizado(boolean autorizado) {
        this.autorizado = autorizado;
    }

    public LocalDateTime getDataAutorizacao() {
        return dataAutorizacao;
    }

    public void setDataAutorizacao(LocalDateTime dataAutorizacao) {
        this.dataAutorizacao = dataAutorizacao;
    }

    public String getUsuarioAutorizador() {
        return usuarioAutorizador;
    }

    public void setUsuarioAutorizador(String usuarioAutorizador) {
        this.usuarioAutorizador = usuarioAutorizador;
    }

    public boolean isEhPreferenciaAprendida() {
        return ehPreferenciaAprendida;
    }

    public void setEhPreferenciaAprendida(boolean ehPreferenciaAprendida) {
        this.ehPreferenciaAprendida = ehPreferenciaAprendida;
    }

    public int getVezesUsadaHistorico() {
        return vezesUsadaHistorico;
    }

    public void setVezesUsadaHistorico(int vezesUsadaHistorico) {
        this.vezesUsadaHistorico = vezesUsadaHistorico;
    }

    public double getScoreConfianca() {
        return scoreConfianca;
    }

    public void setScoreConfianca(double scoreConfianca) {
        this.scoreConfianca = scoreConfianca;
    }

    /**
     * Retorna resumo textual para exibiàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o na UI
     */
    public String getResumoExibicao() {
        StringBuilder sb = new StringBuilder();
        sb.append("Doc: ").append(documento != null ? documento : "-")
          .append(" | Venc: ").append(dtVencimento != null ? dtVencimento.toString() : "-")
          .append(" | Valor: R$ ").append(String.format("%,.2f", valorTitulo))
          .append(" | EstratàƒàƒÃ‚Â‚à‚Ã‚Â©gia: ").append(estrategia != null ? estrategia.getNome() : "-");
        if (contaPagadoraNome != null) {
            sb.append(" àƒàƒÃ‚Â‚à‚Ã‚Â  Conta: ").append(contaPagadoraNome);
        }
        if (valorComplemento > 0) {
            sb.append(" (+ TransferàƒàƒÃ‚Â‚à‚Ã‚Âªncia R$ ").append(String.format("%,.2f", valorComplemento)).append(")");
        }
        return sb.toString();
    }

    /**
     * Retorna descriàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o detalhada para tooltip ou painel lateral
     */
    public String getDetalhamentoCompleto() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== SUGESTàƒàƒÃ‚Â‚à‚Ã‚ÂƒO DE LIQUIDAàƒàƒÃ‚Â‚à‚Ã‚Â‡àƒàƒÃ‚Â‚à‚Ã‚ÂƒO ===\n");
        sb.append("TàƒàƒÃ‚Â‚à‚Ã‚Â­tulo: ").append(documento).append(" - ").append(descricao).append("\n");
        sb.append("Valor: R$ ").append(String.format("%,.2f", valorTitulo)).append("\n");
        sb.append("Vencimento: ").append(dtVencimento).append("\n");
        sb.append("Fornecedor: ").append(cliforNome).append(" (").append(cliforCodigo).append(")\n\n");
        
        sb.append("CONTA PREFERENCIAL: ").append(contaPreferencialNome != null ? contaPreferencialNome : "NàƒàƒÃ‚Â‚à‚Ã‚ÂƒO DEFINIDA").append("\n");
        sb.append("  Saldo: R$ ").append(String.format("%,.2f", saldoContaPreferencial)).append("\n");
        sb.append("  Modo preferido: ").append(modoPreferencial != null ? modoPreferencial.getCodigo() : "-").append("\n\n");
        
        sb.append("CONTA PAGADORA SUGERIDA: ").append(contaPagadoraNome).append("\n");
        sb.append("  Saldo: R$ ").append(String.format("%,.2f", saldoContaPagadora)).append("\n");
        sb.append("  Modo: ").append(modoEfetivo != null ? modoEfetivo.getCodigo() : "-").append("\n\n");
        
        if (valorComplemento > 0) {
            sb.append("COMPLEMENTO (TransferàƒàƒÃ‚Â‚à‚Ã‚Âªncia):\n");
            sb.append("  De: ").append(contaComplementoNome).append("\n");
            sb.append("  Valor: R$ ").append(String.format("%,.2f", valorComplemento)).append("\n");
            sb.append("  Modo: ").append(modoComplemento != null ? modoComplemento.getCodigo() : "-").append("\n\n");
        }
        
        sb.append("ESTRATàƒàƒÃ‚Â‚à‚Ã‚Â‰GIA: ").append(estrategia != null ? estrategia.getNome() : "-").append("\n");
        sb.append("JUSTIFICATIVA: ").append(justificativa).append("\n");
        sb.append("CONFIANàƒàƒÃ‚Â‚à‚Ã‚Â‡A: ").append(String.format("%.0f%%", scoreConfianca * 100)).append("\n");
        
        if (autorizado) {
            sb.append("\nà¢àƒÃ‚Â‚à‚Ã‚ÂœàƒÃ‚Â‚à‚Ã‚Â“ AUTORIZADO em ").append(dataAutorizacao).append(" por ").append(usuarioAutorizador);
        }
        
        return sb.toString();
    }

    @Override
    public String toString() {
        return getResumoExibicao();
    }
}