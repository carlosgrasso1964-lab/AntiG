package dao;

import utilitarios.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Recursos;
import model.Placon;

/**
 * DAO para recursos (contas bancàƒàƒÃ‚Â‚à‚Ã‚Â¡rias/caixas) no jFIP.
 * Usa o padràƒàƒÃ‚Â‚à‚Ã‚Â£o de conexàƒàƒÃ‚Â‚à‚Ã‚Â£o estàƒàƒÃ‚Â‚à‚Ã‚Â¡tico do jFIP (Conexao.faz_conexao()).
 *
 * @author Carlos (Hermes)
 */
public class RecursosDAO {

    public RecursosDAO() {
    }

    public Recursos buscarPorCodigo(String codigo) {
        String sql = "SELECT r.codigo, r.nomebco, r.agencia, r.fluxo, r.limite, r.status, r.fk_gpprinc, " +
                     "g.cod_Geral, g.nome_C " +
                     "FROM tbrecursos r " +
                     "INNER JOIN gpprincipal g ON r.fk_gpprinc = g.cod_Geral " +
                     "WHERE r.codigo = ?";
        try (Connection conn = Conexao.faz_conexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, codigo);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRecursos(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Recursos> listarTodos() {
        List<Recursos> lista = new ArrayList<>();
        String sql = "SELECT r.codigo, r.nomebco, r.agencia, r.fluxo, r.limite, r.status, r.fk_gpprinc, " +
                     "g.cod_Geral, g.nome_C " +
                     "FROM tbrecursos r " +
                     "INNER JOIN gpprincipal g ON r.fk_gpprinc = g.cod_Geral " +
                     "WHERE r.fluxo IN ('S', 'A') " +
                     "ORDER BY r.codigo ASC";
        try (Connection conn = Conexao.faz_conexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(mapRecursos(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public List<Recursos> listarParaFluxoCaixa() {
        // Retorna apenas contas que participam do fluxo de caixa (fluxo = 'S' ou 'A')
        return listarTodos();
    }

    private Recursos mapRecursos(ResultSet rs) throws SQLException {
        Recursos r = new Recursos();
        r.setCodigo(rs.getString("codigo"));
        r.setNomebco(rs.getString("nomebco"));
        r.setAgencia(rs.getString("agencia"));
        r.setFluxo(rs.getString("fluxo"));
        r.setLimite(rs.getDouble("limite"));
        r.setStatus(rs.getString("status"));

        Placon g = new Placon();
        g.setCod_Geral(rs.getString("cod_Geral"));
        g.setNome_C(rs.getString("nome_C"));
        r.setFk_gpprinc(g);

        return r;
    }
}