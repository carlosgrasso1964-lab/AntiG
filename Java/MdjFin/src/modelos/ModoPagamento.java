package modelos;

/**
 * Modos de pagamento disponàƒÃ‚Â­veis no sistema.
 * Define como o dinheiro sai da conta para liquidar um título.
 *
 * @author Carlos (Hermes)
 */
public enum ModoPagamento {
    PIX("PIX", "TransferàƒÃ‚Âªncia instantàƒÃ‚Â¢nea PIX"),
    BOLETO("BOLETO", "Pagamento via boleto bancàƒÃ‚Â¡rio"),
    DEBITO("DàƒÃ‚Â‰BITO", "DàƒÃ‚Â©bito automàƒÃ‚Â¡tico em conta"),
    ESPECIE("ESPàƒÃ‚Â‰CIE", "Pagamento em espàƒÃ‚Â©cie (dinheiro/caixa)"),
    TRANSFERENCIA("TRANSFERàƒÃ‚ÂŠNCIA", "TED/DOC entre contas pràƒÃ‚Â³prias"),
    CHEQUE("CHEQUE", "Pagamento via cheque"),
    CARTAO("CARTàƒÃ‚ÂƒO", "Pagamento via cartàƒÃ‚Â£o de cràƒÃ‚Â©dito/dàƒÃ‚Â©bito");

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