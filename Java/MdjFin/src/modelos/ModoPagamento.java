package modelos;

/**
 * Modos de pagamento disponíveis no sistema.
 * Define como o dinheiro sai da conta para liquidar um título.
 *
 * @author Carlos (Hermes)
 */
public enum ModoPagamento {
    PIX("PIX", "Transferência instantânea PIX"),
    BOLETO("BOLETO", "Pagamento via boleto bancário"),
    DEBITO("DÉBITO", "Débito automático em conta"),
    ESPECIE("ESPÉCIE", "Pagamento em espécie (dinheiro/caixa)"),
    TRANSFERENCIA("TRANSFERÊNCIA", "TED/DOC entre contas próprias"),
    CHEQUE("CHEQUE", "Pagamento via cheque"),
    CARTAO("CARTÃO", "Pagamento via cartão de crédito/Débito");

    private final String codigo;
    private final String descricao;

    ModoPagamento(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public static ModoPagamento fromCodigo(String codigo) {
        for (ModoPagamento m : values()) {
            if (m.codigo.equalsIgnoreCase(codigo)) {
                return m;
            }
        }
        return PIX; // default
    }

    @Override
    public String toString() {
        return codigo + " - " + descricao;
    }
}