package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.BancoException;
import dao.Conexao;
import java.nio.file.Path;
import model.Cliente;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UsuarioControllerTest {
    @TempDir
    Path pasta;

    private Conexao conexao;
    private UsuarioController usuarios;

    @BeforeEach
    void abrirBanco() {
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        usuarios = new UsuarioController(conexao);
    }

    @AfterEach
    void fecharBanco() {
        conexao.close();
    }

    @Test
    void administradorInicialFazLoginComoFuncionario() {
        assertEquals(UsuarioController.TipoUsuario.FUNCIONARIO, usuarios.login("adm", "adm"));
        assertNotNull(usuarios.getFuncionarioLogado());
        assertNull(usuarios.getClienteLogado());
    }

    @Test
    void senhaErradaEhRecusada() {
        assertThrows(IllegalArgumentException.class, () -> usuarios.login("adm", "errada"));
        assertNull(usuarios.getFuncionarioLogado());
    }

    @Test
    void cadastroGravaNoBancoEPermiteLoginPorCpfOuId() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        usuarios.logoff();

        assertTrue(usuarios.usuarioCadastrado("maria"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "123"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("111.111.111-11", "123"));
        assertEquals("Cliente maria", usuarios.getClienteLogado().getNome());
    }

    @Test
    void clienteSemMotoristaInformadoEhOProprioMotorista() {
        Cliente c = usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        assertEquals(c.getCpf(), c.getMotorista().getCpf());
        assertEquals(c.getNome(), c.getMotorista().getNome());
        assertEquals(c.getNumeroCartao(), c.getMotorista().getNumeroCartao());
    }

    @Test
    void naoPermiteCpfOuIdRepetido() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "outra")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("222.222.222-22", "maria")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("333.333.333-33", "adm")));
    }

    @Test
    void cadastroExigeDadosDaCnh() {
        DadosCliente d = Fixtures.cliente("111.111.111-11", "maria");
        d.motoristaValidadeCnh = "";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(d));
        assertFalse(usuarios.usuarioCadastrado("maria"));
    }

    @Test
    void dataInvalidaGeraMensagemClara() {
        DadosCliente d = Fixtures.cliente("111.111.111-11", "maria");
        d.motoristaNascimento = "31/02/1990";
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(d));
        assertTrue(e.getMessage().contains("dd/mm/aaaa"));
    }

    @Test
    void edicaoComCamposEmBrancoMantemValoresAtuais() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        DadosCliente alteracao = new DadosCliente();
        alteracao.email = "nova@email.com";
        alteracao.senha = "nova";
        usuarios.editarMeuPerfil(alteracao);

        Cliente salvo = usuarios.buscarCliente("111.111.111-11");
        assertEquals("nova@email.com", salvo.getEmail());
        assertEquals("Cliente maria", salvo.getNome());
        assertEquals("CNH-111.111.111-11", salvo.getMotorista().getCnh());
        usuarios.logoff();
        assertThrows(IllegalArgumentException.class, () -> usuarios.login("maria", "123"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "nova"));
    }

    @Test
    void cpfNaoPodeSerAlteradoNaEdicao() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        DadosCliente alteracao = new DadosCliente();
        alteracao.cpf = "999.999.999-99";
        assertThrows(IllegalArgumentException.class, () -> usuarios.editarCliente("111.111.111-11", alteracao));
    }

    @Test
    void motoristaDiferenteDoCliente() {
        DadosCliente d = Fixtures.cliente("111.111.111-11", "maria");
        d.motoristaCpf = "555.555.555-55";
        d.motoristaNome = "João Motorista";
        d.motoristaCartao = "5555";
        Cliente c = usuarios.cadastrarCliente(d);

        Cliente salvo = usuarios.buscarCliente(c.getCpf());
        assertEquals("555.555.555-55", salvo.getMotorista().getCpf());
        assertEquals("João Motorista", salvo.getMotorista().getNome());
    }

    @Test
    void removerClienteApagaDoBanco() {
        usuarios.adicionarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        assertEquals(1, usuarios.listarClientes().size());
        usuarios.removerCliente("111.111.111-11");
        assertTrue(usuarios.listarClientes().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> usuarios.buscarCliente("111.111.111-11"));
    }

    @Test
    void dadosPersistemAoReabrirOBanco() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        conexao.close();
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        usuarios = new UsuarioController(conexao);
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "123"));
    }

    @Test
    void erroDeBancoViraMensagemAmigavel() {
        usuarios.cadastrarCliente(Fixtures.cliente("111.111.111-11", "maria"));
        DadosCliente d = Fixtures.cliente("222.222.222-22", "joao");
        d.motoristaCnh = "CNH-111.111.111-11";
        BancoException e = assertThrows(BancoException.class, () -> usuarios.adicionarCliente(d));
        assertTrue(e.getMessage().startsWith("Já existe"));
    }
}
