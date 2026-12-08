package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.BancoException;
import dao.Conexao;
import dao.FuncionarioDAO;
import java.nio.file.Path;
import java.time.LocalDate;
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
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));

        usuarios.logoff();

        assertTrue(usuarios.usuarioCadastrado("maria"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "123"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("11111111111", "123"));
        assertEquals("Cliente maria", usuarios.getClienteLogado().getNome());
    }

    @Test
    void clienteSemMotoristaInformadoEhOProprioMotorista() {
        Cliente c = usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        assertEquals(c.getCpf(), c.getMotorista().getCpf());
        assertEquals(c.getNome(), c.getMotorista().getNome());
        assertEquals(c.getNumeroCartao(), c.getMotorista().getNumeroCartao());
    }

    @Test
    void naoPermiteCpfOuIdRepetido() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "outra")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("22222222222", "maria")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("33333333333", "adm")));
    }

    @Test
    void cadastroExigeDadosDaCnh() {
        DadosCliente d = Fixtures.cliente("11111111111", "maria");
        d.motoristaValidadeCnh = "";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(d));
        assertFalse(usuarios.usuarioCadastrado("maria"));
    }

    @Test
    void dataInvalidaGeraMensagemClara() {
        DadosCliente d = Fixtures.cliente("11111111111", "maria");
        d.motoristaNascimento = "31/02/1990";
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(d));
        assertTrue(e.getMessage().contains("dd/mm/aaaa"));
    }

    @Test
    void edicaoComCamposEmBrancoMantemValoresAtuais() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        DadosCliente alteracao = new DadosCliente();
        alteracao.email = "nova@email.com";
        alteracao.senha = "nova";
        usuarios.editarMeuPerfil(alteracao);

        Cliente salvo = usuarios.buscarCliente("11111111111");
        assertEquals("nova@email.com", salvo.getEmail());
        assertEquals("Cliente maria", salvo.getNome());
        assertEquals("11111111111", salvo.getMotorista().getCnh());
        usuarios.logoff();
        assertThrows(IllegalArgumentException.class, () -> usuarios.login("maria", "123"));
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "nova"));
    }

    @Test
    void cpfNaoPodeSerAlteradoNaEdicao() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        DadosCliente alteracao = new DadosCliente();
        alteracao.cpf = "99999999999";
        assertThrows(IllegalArgumentException.class, () -> usuarios.editarCliente("11111111111", alteracao));
    }

    @Test
    void motoristaDiferenteDoCliente() {
        DadosCliente d = Fixtures.cliente("11111111111", "maria");
        d.motoristaCpf = "55555555555";
        d.motoristaNome = "João Motorista";
        d.motoristaCartao = "5555";
        Cliente c = usuarios.cadastrarCliente(d);

        Cliente salvo = usuarios.buscarCliente(c.getCpf());
        assertEquals("55555555555", salvo.getMotorista().getCpf());
        assertEquals("João Motorista", salvo.getMotorista().getNome());
    }

    @Test
    void removerClienteApagaDoBanco() {
        usuarios.adicionarCliente(Fixtures.cliente("11111111111", "maria"));
        assertEquals(1, usuarios.listarClientes().size());
        usuarios.removerCliente("11111111111");
        assertTrue(usuarios.listarClientes().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> usuarios.buscarCliente("11111111111"));
    }

    @Test
    void dadosPersistemAoReabrirOBanco() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        conexao.close();
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        usuarios = new UsuarioController(conexao);
        assertEquals(UsuarioController.TipoUsuario.CLIENTE, usuarios.login("maria", "123"));
    }

    @Test
    void erroDeBancoViraMensagemAmigavel() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        DadosCliente d = Fixtures.cliente("22222222222", "joao");
        d.motoristaCnh = "11111111111";
        BancoException e = assertThrows(BancoException.class, () -> usuarios.adicionarCliente(d));
        assertTrue(e.getMessage().startsWith("Já existe"));
    }

    @Test
    void cpfDoClienteDeveTerApenasOnzeDigitos() {
        DadosCliente d = Fixtures.cliente("11111111111", "maria");
        d.cpf = "111 1111111";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(d));
        d.cpf = "1111111111";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(d));
    }

    @Test
    void cpfECnhDoMotoristaDevemTerApenasOnzeDigitos() {
        DadosCliente cpfInvalido = Fixtures.cliente("11111111111", "maria");
        cpfInvalido.motoristaCpf = "555 5555555";
        cpfInvalido.motoristaNome = "Motorista";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(cpfInvalido));

        cpfInvalido.motoristaCpf = " 11111111111 ";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(cpfInvalido));

        DadosCliente cnhInvalida = Fixtures.cliente("22222222222", "joao");
        cnhInvalida.motoristaCnh = " 22222222222 ";
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(cnhInvalida));
    }

    @Test
    void motoristaDeveTerMaisDeVinteECincoAnosAoCadastrarOuAtualizar() {
        DadosCliente novo = Fixtures.cliente("11111111111", "maria");
        novo.motoristaNascimento = Entrada.formatar(LocalDate.now().minusYears(25));
        IllegalArgumentException cadastro = assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(novo));
        assertTrue(cadastro.getMessage().contains("data de nascimento do motorista"));

        Cliente cadastrado = usuarios.cadastrarCliente(Fixtures.cliente("22222222222", "joao"));
        DadosCliente alteracao = new DadosCliente();
        alteracao.motoristaNascimento = Entrada.formatar(LocalDate.now().minusYears(25));
        IllegalArgumentException edicao = assertThrows(IllegalArgumentException.class,
                () -> usuarios.editarCliente(cadastrado.getCpf(), alteracao));
        assertEquals("A data de nascimento do motorista não atende aos requisitos legais.", edicao.getMessage());
    }

    @Test
    void cadastroAceitaMotoristaComMaisDeVinteECincoAnosECnhRecemEmitida() {
        DadosCliente dados = Fixtures.cliente("33333333333", "adulto");
        dados.motoristaNascimento = Entrada.formatar(LocalDate.now().minusYears(26));
        dados.motoristaEmissaoCnh = Entrada.formatar(LocalDate.now());

        Cliente cliente = usuarios.cadastrarCliente(dados);

        assertEquals("33333333333", cliente.getMotorista().getCpf());
    }

    @Test
    void emissaoFuturaOuCnhVencidaSaoRecusadasNoCadastro() {
        DadosCliente emissaoFutura = Fixtures.cliente("11111111111", "maria");
        emissaoFutura.motoristaEmissaoCnh = Entrada.formatar(LocalDate.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(emissaoFutura));

        DadosCliente validadePassada = Fixtures.cliente("22222222222", "joao");
        validadePassada.motoristaValidadeCnh = Entrada.formatar(LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> usuarios.cadastrarCliente(validadePassada));
    }

    @Test
    void funcionarioAdicionadoGravaNoBancoEFazLogin() {
        usuarios.login("adm", "adm");
        usuarios.adicionarFuncionario(Fixtures.funcionario("44444444444", "carla"));

        assertEquals(2, usuarios.listarFuncionarios().size());
        FuncionarioDAO.Registro salvo = usuarios.buscarFuncionario("44444444444");
        assertEquals("Atendente", salvo.cargo());
        assertEquals(Fixtures.FILIAL_PRINCIPAL, salvo.filialCnpj());
        assertEquals(2500.0, salvo.salario());

        usuarios.logoff();
        assertEquals(UsuarioController.TipoUsuario.FUNCIONARIO, usuarios.login("carla", "123"));
        assertEquals(UsuarioController.TipoUsuario.FUNCIONARIO, usuarios.login("44444444444", "123"));
    }

    @Test
    void funcionarioNaoRepeteCpfNemLoginDeClientesOuFuncionarios() {
        usuarios.cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
        usuarios.adicionarFuncionario(Fixtures.funcionario("44444444444", "carla"));

        assertThrows(IllegalArgumentException.class,
                () -> usuarios.adicionarFuncionario(Fixtures.funcionario("11111111111", "outro")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.adicionarFuncionario(Fixtures.funcionario("44444444444", "outro")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.adicionarFuncionario(Fixtures.funcionario("55555555555", "maria")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.adicionarFuncionario(Fixtures.funcionario("55555555555", "adm")));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cadastrarCliente(Fixtures.cliente("44444444444", "novo")));
    }

    @Test
    void funcionarioComDadosInvalidosEhRecusado() {
        DadosFuncionario cpfCurto = Fixtures.funcionario("123", "carla");
        assertThrows(IllegalArgumentException.class, () -> usuarios.adicionarFuncionario(cpfCurto));

        DadosFuncionario semCargo = Fixtures.funcionario("44444444444", "carla");
        semCargo.cargo = "";
        assertThrows(IllegalArgumentException.class, () -> usuarios.adicionarFuncionario(semCargo));

        DadosFuncionario salarioNegativo = Fixtures.funcionario("44444444444", "carla");
        salarioNegativo.salario = "-10";
        assertThrows(IllegalArgumentException.class, () -> usuarios.adicionarFuncionario(salarioNegativo));

        DadosFuncionario filialInexistente = Fixtures.funcionario("44444444444", "carla");
        filialInexistente.filialCnpj = "99.999.999/0001-99";
        assertThrows(IllegalArgumentException.class, () -> usuarios.adicionarFuncionario(filialInexistente));

        assertTrue(usuarios.listarFuncionarios().stream().noneMatch(f -> f.cpf().equals("44444444444")));
    }

    @Test
    void editarFuncionarioMantemCamposEmBrancoEAtualizaSenha() {
        usuarios.adicionarFuncionario(Fixtures.funcionario("44444444444", "carla"));
        DadosFuncionario alteracao = new DadosFuncionario();
        alteracao.cargo = "Gerente";
        alteracao.senha = "nova";
        alteracao.filialCnpj = Fixtures.FILIAL_BARRA;

        usuarios.editarFuncionario("44444444444", alteracao);

        FuncionarioDAO.Registro salvo = usuarios.buscarFuncionario("44444444444");
        assertEquals("Gerente", salvo.cargo());
        assertEquals("Funcionário carla", salvo.nome());
        assertEquals("carla@email.com", salvo.email());
        assertEquals(Fixtures.FILIAL_BARRA, salvo.filialCnpj());
        assertThrows(IllegalArgumentException.class, () -> usuarios.login("carla", "123"));
        assertEquals(UsuarioController.TipoUsuario.FUNCIONARIO, usuarios.login("carla", "nova"));
    }

    @Test
    void removerFuncionarioMasNaoOProprioCadastro() {
        usuarios.adicionarFuncionario(Fixtures.funcionario("44444444444", "carla"));
        usuarios.login("adm", "adm");

        assertThrows(IllegalArgumentException.class,
                () -> usuarios.removerFuncionario(usuarios.getFuncionarioLogado().getCpf()));

        usuarios.removerFuncionario("44444444444");
        assertFalse(usuarios.usuarioCadastrado("carla"));
        assertThrows(IllegalArgumentException.class, () -> usuarios.removerFuncionario("44444444444"));
    }
}
