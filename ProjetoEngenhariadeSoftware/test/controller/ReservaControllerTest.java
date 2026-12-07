package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.Conexao;
import dao.ContratoDAO;
import dao.ReservaDAO;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import model.Carro;
import model.Cliente;
import model.Reserva;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReservaControllerTest {
    @TempDir
    Path pasta;

    private Conexao conexao;
    private FrotaController frota;
    private ReservaController reservas;
    private Cliente cliente;

    @BeforeEach
    void preparar() {
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        frota = new FrotaController(conexao);
        reservas = new ReservaController(conexao, frota);
        cliente = new UsuarioController(conexao).cadastrarCliente(Fixtures.cliente("11111111111", "maria"));
    }

    @AfterEach
    void fecharBanco() {
        conexao.close();
    }

    private ReservaController.ReservaConcluida reservarOnix() {
        reservas.iniciarReserva(cliente, "A", Fixtures.hoje(), Fixtures.daquiA(3), "300");
        reservas.escolherCarro(Fixtures.CHASSI_ONIX);
        reservas.gerarContrato("PIX");
        reservas.gerarPagamento();
        return reservas.confirmarPagamento();
    }

    @Test
    void fluxoCompletoDeReservaGravaTudoNoBanco() {
        ReservaController.ReservaConcluida r = reservarOnix();

        assertEquals(Reserva.Status.EXECUTANDO, r.reserva().getStatus());
        assertEquals(360.0, r.contrato().getValor(), 0.001);
        assertEquals(360.0, r.nfs().getValor(), 0.001);
        assertTrue(r.entregaImediata());
        assertNull(reservas.getReservaEmAndamento());

        ReservaDAO.Registro salvo = reservas.reservasDoCliente(cliente.getCpf()).get(0);
        assertEquals("EXECUTANDO", salvo.status());
        assertEquals(Fixtures.CHASSI_ONIX, salvo.carroChassi());
        assertEquals(1, reservas.contratosDoCliente(cliente.getCpf()).size());
        assertEquals(1, reservas.notasDoCliente(cliente.getCpf()).size());

        conexao.close();
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        assertEquals(Carro.Estado.ALUGADO, new FrotaController(conexao).buscarCarro(Fixtures.CHASSI_ONIX).getEstado());
    }

    @Test
    void carroAlugadoNaoApareceComoDisponivelEhSugeridoSimilar() {
        reservarOnix();
        Cliente outro = new UsuarioController(conexao).adicionarCliente(Fixtures.cliente("22222222222", "joao"));

        reservas.iniciarReserva(outro, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        assertFalse(reservas.carroDisponivel(Fixtures.CHASSI_ONIX));
        List<String> disponiveis = reservas.carrosDisponiveis().stream().map(Carro::getChassi).toList();
        assertEquals(List.of("9BWZZZ377VT004252"), disponiveis);

        List<Carro> alternativas = reservas.alternativas(Fixtures.CHASSI_ONIX);
        assertFalse(alternativas.isEmpty());
        assertTrue(alternativas.stream().noneMatch(c -> c.getChassi().equals(Fixtures.CHASSI_ONIX)));
        assertTrue(alternativas.stream().allMatch(c -> c.getGrupo().ordinal() >= Carro.Grupo.A.ordinal()));
    }

    @Test
    void upgradeMantemATarifaDoGrupoPedido() {
        reservas.iniciarReserva(cliente, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        reservas.escolherCarro(Fixtures.CHASSI_COROLLA);
        assertEquals(240.0, reservas.gerarContrato("DINHEIRO").getValor(), 0.001);
    }

    @Test
    void naoPermiteCarroDeGrupoInferior() {
        reservas.iniciarReserva(cliente, "B", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        assertThrows(IllegalArgumentException.class, () -> reservas.escolherCarro(Fixtures.CHASSI_ONIX));
    }

    @Test
    void periodoInvalidoEhRecusadoPeloModel() {
        assertThrows(IllegalArgumentException.class,
                () -> reservas.iniciarReserva(cliente, "A", Fixtures.daquiA(3), Fixtures.daquiA(1), "100"));
        assertThrows(IllegalArgumentException.class,
                () -> reservas.iniciarReserva(cliente, "A", "ontem", Fixtures.daquiA(1), "100"));
        assertTrue(reservas.reservasDoCliente(cliente.getCpf()).isEmpty());
    }

    @Test
    void cartaoPrecisaSerDoMotorista() {
        DadosCliente semCartao = Fixtures.cliente("33333333333", "sem-cartao");
        semCartao.numeroCartao = "";
        Cliente c = new UsuarioController(conexao).adicionarCliente(semCartao);

        reservas.iniciarReserva(c, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        reservas.escolherCarro(Fixtures.CHASSI_ONIX);
        reservas.gerarContrato("CARTAO_CREDITO");
        assertThrows(IllegalStateException.class, () -> reservas.gerarPagamento());
    }

    @Test
    void cancelarReservaCancelaContratoNoBanco() {
        reservas.iniciarReserva(cliente, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        reservas.escolherCarro(Fixtures.CHASSI_ONIX);
        reservas.gerarContrato("BOLETO");
        reservas.cancelarReservaEmAndamento();

        assertEquals("CANCELADA", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());
        ContratoDAO.Registro contrato = reservas.contratosDoCliente(cliente.getCpf()).get(0);
        assertFalse(contrato.ativo());
        assertEquals(Carro.Estado.DISPONIVEL, frota.buscarCarro(Fixtures.CHASSI_ONIX).getEstado());
    }

    @Test
    void reservaAbandonadaHaMaisDe30MinutosEhCanceladaAoReiniciar() throws Exception {
        reservas.iniciarReserva(cliente, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        int id = reservas.reservasDoCliente(cliente.getCpf()).get(0).id();

        new ReservaController(conexao, frota);
        assertEquals("ABERTA", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());

        try (var st = conexao.get().prepareStatement("UPDATE reserva SET criada_em = ? WHERE id = ?")) {
            st.setString(1, java.time.LocalDateTime.now().minusHours(1).toString());
            st.setInt(2, id);
            st.executeUpdate();
        }
        new ReservaController(conexao, frota);
        assertEquals("CANCELADA", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());
    }
    @Test
    void devolucaoNaMesmaFilialCobraImpostoMaisTaxaLocal() {
        ReservaController.ReservaConcluida r = reservarOnix();
        assertEquals(1, reservas.reservasParaDevolucao().size());

        ReservaController.DevolucaoConcluida d = reservas.registrarDevolucao(
                String.valueOf(r.id()), "250", Fixtures.FILIAL_PRINCIPAL, "10", "50");

        assertTrue(d.carroLiberado());
        assertEquals(360 * 0.02 + 10, d.taxas(), 0.001);
        assertEquals("FINALIZADA", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());
        assertEquals(2, reservas.notasDoCliente(cliente.getCpf()).size());
        Carro carro = frota.buscarCarro(Fixtures.CHASSI_ONIX);
        assertEquals(Carro.Estado.DISPONIVEL, carro.getEstado());
        assertEquals(250, carro.getQuilometragem());
        assertTrue(reservas.reservasParaDevolucao().isEmpty());
    }

    @Test
    void devolucaoEmOutraFilialCobraTaxaExtraETransfereOCarro() {
        ReservaController.ReservaConcluida r = reservarOnix();
        ReservaController.DevolucaoConcluida d = reservas.registrarDevolucao(
                String.valueOf(r.id()), "100", Fixtures.FILIAL_BARRA, "10", "50");

        assertEquals(360 * 0.02 + 10 + 50, d.taxas(), 0.001);
        conexao.close();
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        Carro salvo = new FrotaController(conexao).buscarCarro(Fixtures.CHASSI_ONIX);
        assertEquals(Fixtures.FILIAL_BARRA, salvo.getFilial().getCnpj());
        assertEquals(Carro.Estado.DISPONIVEL, salvo.getEstado());
    }

    @Test
    void funcionarioCancelaEReativaContrato() {
        ReservaController.ReservaConcluida r = reservarOnix();
        String id = String.valueOf(reservas.listarContratos().get(0).id());
        reservas.definirContratoAtivo(id, false);
        assertFalse(reservas.buscarContrato(id).ativo());
        reservas.definirContratoAtivo(id, true);
        assertTrue(reservas.buscarContrato(id).ativo());
        assertEquals(r.id(), reservas.buscarContrato(id).reservaId());
    }

    @Test
    void colocarCarroComReservaAbertaEmManutencaoCancelaReservaEContrato() {
        reservas.iniciarReserva(cliente, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");
        reservas.escolherCarro(Fixtures.CHASSI_ONIX);
        reservas.gerarContrato("PIX");

        DadosCarro edicao = new DadosCarro();
        edicao.estado = Carro.Estado.EM_MANUTENCAO.name();
        reservas.editarCarro(Fixtures.CHASSI_ONIX, edicao);

        assertEquals("CANCELADA", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());
        assertFalse(reservas.contratosDoCliente(cliente.getCpf()).get(0).ativo());
        assertEquals(Carro.Estado.EM_MANUTENCAO, frota.buscarCarro(Fixtures.CHASSI_ONIX).getEstado());
        assertNull(reservas.getReservaEmAndamento());
    }

    @Test
    void carroAlugadoNaoPodeSerColocadoEmManutencao() {
        reservarOnix();
        DadosCarro edicao = new DadosCarro();
        edicao.estado = Carro.Estado.EM_MANUTENCAO.name();

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> reservas.editarCarro(Fixtures.CHASSI_ONIX, edicao));

        assertTrue(erro.getMessage().contains("está alugado"));
        assertEquals(Carro.Estado.ALUGADO, frota.buscarCarro(Fixtures.CHASSI_ONIX).getEstado());
        assertEquals("EXECUTANDO", reservas.reservasDoCliente(cliente.getCpf()).get(0).status());
    }

    @Test
    void motoristaComMaisDeVinteECincoAnosECnhRecemEmitidaPodeReservar() {
        DadosCliente dados = Fixtures.cliente("44444444444", "adulto");
        dados.motoristaNascimento = Entrada.formatar(LocalDate.now().minusYears(26));
        dados.motoristaEmissaoCnh = Fixtures.hoje();
        Cliente adulto = new UsuarioController(conexao).cadastrarCliente(dados);

        Reserva reserva = reservas.iniciarReserva(adulto, "A", Fixtures.hoje(), Fixtures.daquiA(2), "100");

        assertEquals(Reserva.Status.ABERTA, reserva.getStatus());
    }
}
