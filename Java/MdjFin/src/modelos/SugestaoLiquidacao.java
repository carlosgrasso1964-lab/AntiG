package modelos;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Representa uma sugestão inteligente de liquidaàƒÃ‚Â§àƒÃ‚Â£o para um título a pagar no Painel DiàƒÃ‚Â¡rio.
 * ContàƒÃ‚Â©m a estratàƒÃ‚Â©gia recomendada, contas envolvidas, valores, justificativa e status de autorizaàƒÃ‚Â§àƒÃ‚Â£o.
 *
 * @author Carlos (Hermes)
 */
public class SugestaoLiquidacao {
    // IdentificaàƒÃ‚Â§àƒÃ‚Â£o do título original
    private int idMovimento;
    private String documento;
    private String descricao;
    private double valorTitulo;
    private LocalDate dtVencimento;
    private String cliforCodigo;
    private String cliforNome;

    // Conta preferencial do título (definida no cadastro ou aprendida)
    private String contaPreferencialId;
    private String contaPreferencialNome;
    private double saldoContaPreferencial;
    private ModoPagamento modoPreferencial;

    // Conta que efetivamente pagaràƒÃ‚Â¡ (pode ser diferente da preferencial)
    private String contaPagadoraId;
    private String contaPagadoraNome;
    private double saldoContaPagadora;
    private ModoPagamento modoEfetivo;

    // Conta de complemento (se houver transferàƒÃ‚Âªncia)
    private String contaComplementoId;
    private String contaComplementoNome;
    private double valorComplemento;
    private ModoPagamento modoComplemento;

    // EstratàƒÃ‚Â©gia e decisão
    private EstrategiaExecucao estrategia;
    private String justificativa;
    private boolean autorizado = false;
    private LocalDateTime dataAutorizacao;
    private String usuarioAutorizador;

    // Metadados de aprendizado
    private boolean ehPreferenciaAprendida = false;
    private int vezesUsadaHistorico = 0;
    private double scoreConfianca = 0.0; // 0.0 a 1.0

    // Construtor padràƒÃ‚Â£o
    public SugestaoLiquidacao() {
    }

    // Construtor principal para título a pagar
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
     * Retorna resumo textual para exibiàƒÃ‚Â§àƒÃ‚Â£o na UI
     */
    public String getResumoExibicao() {
        StringBuilder sb = new StringBuilder();
        sb.append("Doc: ").append(documento != null ? documento : "-")
          .append(" | Venc: ").append(dtVencimento != null ? dtVencimento.toString() : "-")
          .append(" | Valor: R$ ").append(String.format("%,.2f", valorTitulo))
          .append(" | EstratàƒÃ‚Â©gia: ").append(estrategia != null ? estrategia.getNome() : "-");
        if (contaPagadoraNome != null) {
            sb.append(" àƒÃ‚Â  Conta: ").append(contaPagadoraNome);
        }
        if (valorComplemento > 0) {
            sb.append(" (+ TransferàƒÃ‚Âªncia R$ ").append(String.format("%,.2f", valorComplemento)).append(")");
        }
        return sb.toString();
    }

    /**
     * Retorna descriàƒÃ‚Â§àƒÃ‚Â£o detalhada para tooltip ou painel lateral
     */
    public String getDetalhamentoCompleto() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== SUGESTàƒÃ‚ÂƒO DE LIQUIDAàƒÃ‚Â‡àƒÃ‚ÂƒO ===\n");
        sb.append("título: ").append(documento).append(" - ").append(descricao).append("\n");
        sb.append("Valor: R$ ").append(String.format("%,.2f", valorTitulo)).append("\n");
        sb.append("Vencimento: ").append(dtVencimento).append("\n");
        sb.append("Fornecedor: ").append(cliforNome).append(" (").append(cliforCodigo).append(")\n\n");
        
        sb.append("CONTA PREFERENCIAL: ").append(contaPreferencialNome != null ? contaPreferencialNome : "NàƒÃ‚ÂƒO DEFINIDA").append("\n");
        sb.append("  Saldo: R$ ").append(String.format("%,.2f", saldoContaPreferencial)).append("\n");
        sb.append("  Modo preferido: ").append(modoPreferencial != null ? modoPreferencial.getCodigo() : "-").append("\n\n");
        
        sb.append("CONTA PAGADORA SUGERIDA: ").append(contaPagadoraNome).append("\n");
        sb.append("  Saldo: R$ ").append(String.format("%,.2f", saldoContaPagadora)).append("\n");
        sb.append("  Modo: ").append(modoEfetivo != null ? modoEfetivo.getCodigo() : "-").append("\n\n");
        
        if (valorComplemento > 0) {
            sb.append("COMPLEMENTO (TransferàƒÃ‚Âªncia):\n");
            sb.append("  De: ").append(contaComplementoNome).append("\n");
            sb.append("  Valor: R$ ").append(String.format("%,.2f", valorComplemento)).append("\n");
            sb.append("  Modo: ").append(modoComplemento != null ? modoComplemento.getCodigo() : "-").append("\n\n");
        }
        
        sb.append("ESTRATàƒÃ‚Â‰GIA: ").append(estrategia != null ? estrategia.getNome() : "-").append("\n");
        sb.append("JUSTIFICATIVA: ").append(justificativa).append("\n");
        sb.append("CONFIANàƒÃ‚Â‡A: ").append(String.format("%.0f%%", scoreConfianca * 100)).append("\n");
        
        if (autorizado) {
            sb.append("\nà¢Ã‚ÂœÃ‚Â“ AUTORIZADO em ").append(dataAutorizacao).append(" por ").append(usuarioAutorizador);
        }
        
        return sb.toString();
    }

    @Override
    public String toString() {
        return getResumoExibicao();
    }
}