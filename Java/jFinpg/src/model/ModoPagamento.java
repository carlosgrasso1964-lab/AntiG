package model;

/**
 * Enumeração dos 6 modos de pagamento suportados pelo motor de sugestões.
 */
public enum ModoPagamento {

    PIX("PIX", "Pix", 1),
    TED("TED", "TED", 2),
    DOC("DOC", "DOC", 3),
    BOLETO("BOLETO", "Boleto", 4),
    CARTAO("CARTAO", "Cartão de Crédito", 5),
    DINHEIRO("DINHEIRO", "Dinheiro", 6),
    TRANSFERENCIA("TRANSFERENCIA", "transferência entre contas", 7);

    private final String codigo;
    private final String descricao;
    private final int ordem;

    ModoPagamento(String codigo, String descricao, int ordem) {
        this.codigo = codigo;
        this.descricao = descricao;
        this.ordem = ordem;
    }

    public String getCodigo() { return codigo; }
    public String getDescricao() { return descricao; }
    public int getOrdem() { return ordem; }

    public static ModoPagamento fromCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) return PIX;
        for (ModoPagamento m : values()) {
            if (m.codigo.equalsIgnoreCase(codigo)) return m;
        }
        return PIX;
    }

    @Override
    public String toString() { return descricao; }
}