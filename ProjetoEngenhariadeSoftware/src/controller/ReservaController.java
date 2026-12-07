package controller;

import static controller.Entrada.dataObrigatoria;
import static controller.Entrada.decimal;
import static controller.Entrada.enumValor;
import static controller.Entrada.inteiro;

import dao.Conexao;
import dao.ContratoDAO;
import dao.NfsDAO;
import dao.ReservaDAO;
import dao.TarifaDAO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Carro;
import model.Cliente;
import model.Contrato;
import model.Devolucao;
import model.Filial;
import model.FormaPagamento;
import model.NFS;
import model.Pagamento;
import model.Reserva;

public class ReservaController {
    static final boolean SEGURO_NACIONAL_COMPATIVEL = true;
    public static final String BANCO_RECEBEDOR = "Banco da locadora Você-Aluga";

    public record ReservaConcluida(int id, Reserva reserva, Contrato contrato, NFS nfs, boolean entregaImediata) {
    }

    public record DevolucaoConcluida(int reservaId, boolean carroLiberado, double taxas, NFS nfs) {
    }

    private final FrotaController frota;
    private final ReservaDAO reservaDAO;
    private final ContratoDAO contratoDAO;
    private final NfsDAO nfsDAO;
    private final TarifaDAO tarifaDAO;

    private Reserva atual;
    private int atualId;
    private Carro.Grupo atualGrupo;
    private int atualKm;
    private Pagamento pagamentoAtual;

    private final Map<Integer, Reserva> emExecucao = new LinkedHashMap<>();

    public ReservaController(Conexao conexao, FrotaController frota) {
        this.frota = frota;
        this.reservaDAO = new ReservaDAO(conexao);
        this.contratoDAO = new ContratoDAO(conexao);
        this.nfsDAO = new NfsDAO(conexao);
        this.tarifaDAO = new TarifaDAO(conexao);
        cancelarReservasAbandonadas();
    }

    private void cancelarReservasAbandonadas() {
        LocalDateTime limite = LocalDateTime.now().minusMinutes(30);
        for (ReservaDAO.Registro r : reservaDAO.listarAbertasCriadasAntesDe(limite)) {
            reservaDAO.atualizarStatus(r.id(), Reserva.Status.CANCELADA);
            contratoDAO.desativarPorReserva(r.id());
        }
    }

    public double tarifaDiaria(String grupo) {
        return tarifaDAO.valorDiaria(Entrada.grupo(grupo));
    }

    public Reserva iniciarReserva(Cliente cliente, String grupo, String retirada, String devolucao,
                                  String kmPrevistos) {
        if (cliente == null) {
            throw new IllegalStateException("Faça login como cliente para reservar.");
        }
        cancelarReservaEmAndamento();
        Carro.Grupo g = Entrada.grupo(grupo);
        LocalDate ret = dataObrigatoria(retirada, "Data de retirada");
        LocalDate dev = dataObrigatoria(devolucao, "Data de devolução");
        int km = inteiro(kmPrevistos, "Quilometragem prevista");
        double diaria = tarifaDAO.valorDiaria(g);

        Reserva reserva = cliente.criarReserva(g, ret, dev, cliente.getMotorista().getCnh(), km,
                SEGURO_NACIONAL_COMPATIVEL, diaria);
        atual = reserva;
        atualGrupo = g;
        atualKm = km;
        atualId = reservaDAO.inserir(reserva, g.name(), km);
        return reserva;
    }

    public Reserva getReservaEmAndamento() {
        return atual;
    }

    public Carro editarCarro(String chassi, DadosCarro dados) {
        Carro carro = frota.buscarCarro(chassi);
        Carro.Estado estado = enumValor(Carro.Estado.class, dados.estado, "Estado");
        List<ReservaDAO.Registro> abertas = List.of();
        if (estado == Carro.Estado.EM_MANUTENCAO) {
            if (carro.getEstado() == Carro.Estado.ALUGADO
                    || !reservaDAO.listarPorCarroEStatus(chassi, Reserva.Status.EXECUTANDO).isEmpty()) {
                throw new IllegalStateException("O carro está alugado e não pode ser colocado em manutenção.");
            }
            abertas = reservaDAO.listarPorCarroEStatus(chassi, Reserva.Status.ABERTA);
        }

        Carro editado = frota.editarCarro(chassi, dados);
        if (estado == Carro.Estado.EM_MANUTENCAO) {
            carro.cancelarReservasAbertas();
            for (ReservaDAO.Registro reserva : abertas) {
                reservaDAO.atualizarStatus(reserva.id(), Reserva.Status.CANCELADA);
                contratoDAO.desativarPorReserva(reserva.id());
            }
            if (atual != null && atual.getCarro() == carro
                    && atual.getStatus() == Reserva.Status.CANCELADA) {
                limparAtual();
            }
        }
        return editado;
    }

    public Carro.Grupo getGrupoEmAndamento() {
        return atualGrupo;
    }

    public List<Carro> carrosDisponiveis() {
        exigirReserva();
        return frota.listarCarros(atualGrupo).stream()
                .filter(c -> c.isDisponivel(atual.getDataRetirada(), atual.getDataDevolucao(), atualKm))
                .toList();
    }

    public boolean carroDisponivel(String chassi) {
        exigirReserva();
        Carro c = frota.buscarCarro(chassi);
        return c.getGrupo().ordinal() >= atualGrupo.ordinal()
                && c.isDisponivel(atual.getDataRetirada(), atual.getDataDevolucao(), atualKm);
    }

    public List<Carro> alternativas(String chassi) {
        exigirReserva();
        Carro referencia = frota.buscarCarro(chassi);
        List<Carro> frotaToda = frota.listarCarros();
        List<Carro> resultado = new ArrayList<>();
        for (Carro c : referencia.similares(frotaToda, atual.getDataRetirada(), atual.getDataDevolucao(), atualKm)) {
            if (c.getGrupo().ordinal() >= atualGrupo.ordinal()) {
                resultado.add(c);
            }
        }
        for (Carro c : referencia.upgrades(frotaToda, atual.getDataRetirada(), atual.getDataDevolucao(), atualKm)) {
            if (!resultado.contains(c)) {
                resultado.add(c);
            }
        }
        return resultado;
    }

    public Carro escolherCarro(String chassi) {
        exigirReserva();
        Carro carro = frota.buscarCarro(chassi);
        atual.escolherCarro(carro);
        reservaDAO.atualizar(atualId, atual);
        return carro;
    }

    public boolean clienteEhOMotorista() {
        exigirReserva();
        return atual.getCliente().getCpf().equals(atual.getMotorista().getCpf());
    }

    public Contrato gerarContrato(String formaPagamento) {
        exigirReserva();
        FormaPagamento forma = enumValor(FormaPagamento.class, formaPagamento, "Forma de pagamento");
        Contrato contrato = atual.gerarContrato(forma);
        contratoDAO.inserir(atualId, contrato);
        reservaDAO.atualizar(atualId, atual);
        return contrato;
    }

    public Pagamento gerarPagamento() {
        exigirReserva();
        if (atual.getContrato() == null) {
            throw new IllegalStateException("Gere o contrato antes do pagamento.");
        }
        pagamentoAtual = atual.gerarPagamento(atual.getContrato().getFormaPagamento(),
                atual.getMotorista().getNumeroCartao());
        return pagamentoAtual;
    }

    public ReservaConcluida confirmarPagamento() {
        exigirReserva();
        if (pagamentoAtual == null) {
            throw new IllegalStateException("Gere o pagamento antes de confirmar.");
        }
        try {
            pagamentoAtual.confirmar();
        } catch (IllegalStateException e) {
            cancelarReservaEmAndamento();
            throw e;
        }
        Carro carro = atual.getCarro();
        carro.atualizarPreparacao(true, true);
        atual.executar();

        frota.salvarSituacao(carro);
        reservaDAO.atualizar(atualId, atual);
        Filial filial = carro.getFilial();
        NFS nfs = pagamentoAtual.emitirNFS(filial == null ? "" : filial.getCnpj(), BANCO_RECEBEDOR);
        nfsDAO.inserir(atualId, nfs);

        ReservaConcluida resultado = new ReservaConcluida(atualId, atual, atual.getContrato(), nfs,
                !atual.getDataRetirada().isAfter(LocalDate.now()));
        emExecucao.put(atualId, atual);
        limparAtual();
        return resultado;
    }

    public void cancelarReservaEmAndamento() {
        if (atual == null) {
            return;
        }
        if (atual.getStatus() == Reserva.Status.ABERTA) {
            atual.cancelar();
        }
        reservaDAO.atualizar(atualId, atual);
        contratoDAO.desativarPorReserva(atualId);
        limparAtual();
    }

    private void limparAtual() {
        atual = null;
        atualId = 0;
        atualGrupo = null;
        atualKm = 0;
        pagamentoAtual = null;
    }

    private void exigirReserva() {
        if (atual == null) {
            throw new IllegalStateException("Nenhuma reserva em andamento.");
        }
    }

    public List<ReservaDAO.Registro> reservasParaDevolucao() {
        List<ReservaDAO.Registro> lista = new ArrayList<>();
        for (Integer id : emExecucao.keySet()) {
            ReservaDAO.Registro r = reservaDAO.buscar(id);
            if (r != null) {
                lista.add(r);
            }
        }
        return lista;
    }

    public DevolucaoConcluida registrarDevolucao(String reservaId, String kmRodados, String cnpjDestino,
                                                 String taxaLocal, String taxaOutraFilial) {
        int id = inteiro(reservaId, "Reserva");
        Reserva reserva = emExecucao.get(id);
        if (reserva == null) {
            throw new IllegalArgumentException("Reserva " + id + " não está em execução nesta sessão.");
        }
        Filial destino = frota.buscarFilial(cnpjDestino);
        LocalDate hoje = LocalDate.now();
        Devolucao devolucao = new Devolucao(reserva,
                hoje.isBefore(reserva.getDataRetirada()) ? reserva.getDataRetirada() : hoje,
                inteiro(kmRodados, "Km rodados"), destino);

        boolean liberado = devolucao.revisar();
        double taxas = devolucao.calcularTaxas(
                Entrada.vazio(taxaLocal) ? 0 : decimal(taxaLocal, "Taxa local"),
                Entrada.vazio(taxaOutraFilial) ? 0 : decimal(taxaOutraFilial, "Taxa de outra filial"));
        Pagamento pagamento = devolucao.gerarPagamentoTaxas(reserva.getContrato().getFormaPagamento(),
                reserva.getMotorista().getNumeroCartao());
        pagamento.confirmar();
        devolucao.finalizar();

        frota.salvarSituacao(reserva.getCarro());
        reservaDAO.atualizar(id, reserva);
        NFS nfs = pagamento.emitirNFS(destino.getCnpj(), BANCO_RECEBEDOR);
        nfsDAO.inserir(id, nfs);
        emExecucao.remove(id);
        return new DevolucaoConcluida(id, liberado, taxas, nfs);
    }

    public List<ReservaDAO.Registro> reservasDoCliente(String cpf) {
        return reservaDAO.listarPorCliente(cpf);
    }

    public List<ContratoDAO.Registro> contratosDoCliente(String cpf) {
        return contratoDAO.listarPorCpf(cpf);
    }

    public List<ContratoDAO.Registro> listarContratos() {
        return contratoDAO.listar();
    }

    public ContratoDAO.Registro buscarContrato(String id) {
        ContratoDAO.Registro c = contratoDAO.buscar(inteiro(id, "Número do contrato"));
        if (c == null) {
            throw new IllegalArgumentException("Contrato " + id.trim() + " não encontrado.");
        }
        return c;
    }

    public void definirContratoAtivo(String id, boolean ativo) {
        contratoDAO.definirAtivo(buscarContrato(id).id(), ativo);
    }

    public List<NfsDAO.Registro> notasDoCliente(String cpf) {
        return nfsDAO.listarPorCpf(cpf);
    }
}
