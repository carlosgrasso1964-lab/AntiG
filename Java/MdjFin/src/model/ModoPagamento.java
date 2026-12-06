package model;

/**
 * Modos de pagamento disponàƒàƒÃ‚Â‚à‚Ã‚Â­veis no sistema.
 * Define como o dinheiro sai da conta para liquidar um tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo.
 *
 * @author Carlos (Hermes)
 */
public enum ModoPagamento {
    PIX("PIX", "TransferàƒàƒÃ‚Â‚à‚Ã‚Âªncia instantàƒàƒÃ‚Â‚à‚Ã‚Â¢nea PIX"),
    BOLETO("BOLETO", "Pagamento via boleto bancàƒàƒÃ‚Â‚à‚Ã‚Â¡rio"),
    DEBITO("DàƒàƒÃ‚Â‚à‚Ã‚Â‰BITO", "DàƒàƒÃ‚Â‚à‚Ã‚Â©bito automàƒàƒÃ‚Â‚à‚Ã‚Â¡tico em conta"),
    ESPECIE("ESPàƒàƒÃ‚Â‚à‚Ã‚Â‰CIE", "Pagamento em espàƒàƒÃ‚Â‚à‚Ã‚Â©cie (dinheiro/caixa)"),
    TRANSFERENCIA("TRANSFERàƒàƒÃ‚Â‚à‚Ã‚ÂŠNCIA", "TED/DOC entre contas pràƒàƒÃ‚Â‚à‚Ã‚Â³prias"),
    CHEQUE("CHEQUE", "Pagamento via cheque"),
    CARTAO("CARTàƒàƒÃ‚Â‚à‚Ã‚ÂƒO", "Pagamento via cartàƒàƒÃ‚Â‚à‚Ã‚Â£o de cràƒàƒÃ‚Â‚à‚Ã‚Â©dito/dàƒàƒÃ‚Â‚à‚Ã‚Â©bito");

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