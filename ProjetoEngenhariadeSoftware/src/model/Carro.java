package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class Carro {
    public enum Grupo { A, B, C }
    public enum Estado { DISPONIVEL, ALUGADO, EM_MANUTENCAO, INDISPONIVEL }

    private final String chassi;
    private String placa;
    private String cor;
    private final String modelo;
    private final int ano;
    private final String marca;
    private final Grupo grupo;
    private Estado estado = Estado.DISPONIVEL;
    private Filial filial;
    private final List<Reserva> reservas = new ArrayList<>();
    private int quilometragem;
    private int kmUltimaRevisao;
    private LocalDate dataUltimaRevisao;
    private boolean limpo;
    private boolean abastecido;

    public Carro(String chassi, String placa, String cor, String modelo,
                 int ano, String marca, Grupo grupo) {
        this(chassi, placa, cor, modelo, ano, marca, grupo, 0, 0, LocalDate.now());
    }

    public Carro(String chassi, String placa, String cor, String modelo, int ano,
                 String marca, Grupo grupo, int quilometragem, int kmUltimaRevisao,
                 LocalDate dataUltimaRevisao) {
        if (quilometragem < 0 || kmUltimaRevisao < 0 || kmUltimaRevisao > quilometragem) {
            throw new IllegalArgumentException("Quilometragem inválida");
        }
        this.chassi = Objects.requireNonNull(chassi, "Chassi obrigatório");
        this.placa = placa;
        this.cor = cor;
        this.modelo = modelo;
        this.ano = ano;
        this.marca = marca;
        this.grupo = grupo == null ? Grupo.A : grupo;
        this.quilometragem = quilometragem;
        this.kmUltimaRevisao = kmUltimaRevisao;
        this.dataUltimaRevisao = Objects.requireNonNull(dataUltimaRevisao, "Data da última revisão obrigatória");
    }

    public boolean isDisponivel(LocalDate retirada, LocalDate devolucao, int kmPrevistos) {
        return isDisponivel(retirada, devolucao, kmPrevistos, null);
    }

    boolean isDisponivel(LocalDate retirada, LocalDate devolucao, int kmPrevistos,
                         Reserva reservaSolicitante) {
        if (retirada == null || devolucao == null || !devolucao.isAfter(retirada)
                || kmPrevistos < 0) return false;
        if (estado == Estado.EM_MANUTENCAO || estado == Estado.INDISPONIVEL) return false;
        boolean possuiReservaAtiva = false;
        for (Reserva reserva : new ArrayList<>(reservas)) {
            if (reserva == reservaSolicitante || !reserva.isAtiva()) continue;
            possuiReservaAtiva = true;
            if (retirada.isBefore(reserva.getDataDevolucao())
                    && reserva.getDataRetirada().isBefore(devolucao)) return false;
        }
        if (estado == Estado.ALUGADO && !possuiReservaAtiva) return false;
        if (!estaEmDia(retirada, quilometragem + kmPrevistos)) return false;
        return estaEmDia(devolucao, quilometragem + kmPrevistos);
    }

    public boolean estaEmDia(LocalDate data, int kmPrevistos) {
        return data != null && dataUltimaRevisao != null && kmPrevistos >= quilometragem
                && data.isBefore(dataUltimaRevisao.plusMonths(3))
                && kmPrevistos - kmUltimaRevisao < 10000;
    }

    public List<Carro> similares(List<Carro> frota) {
        LocalDate hoje = LocalDate.now();
        return similares(frota, hoje, hoje.plusDays(1), 0);
    }

    public List<Carro> similares(List<Carro> frota, LocalDate retirada,
                                 LocalDate devolucao, int kmPrevistos) {
        Objects.requireNonNull(frota, "Frota obrigatória");
        List<Carro> resultado = new ArrayList<>();
        for (Carro carro : frota) {
            if (carro != null && carro != this
                    && contarCaracteristicasComuns(carro) >= 2
                    && carro.isDisponivel(retirada, devolucao, kmPrevistos)) {
                resultado.add(carro);
            }
        }
        resultado.sort(Comparator
                .comparing((Carro carro) -> !mesmo(modelo, carro.modelo))
                .thenComparing(carro -> carro.grupo != grupo)
                .thenComparing(Comparator.comparingInt(this::contarCaracteristicasComuns).reversed()));
        return resultado;
    }

    public List<Carro> upgrades(List<Carro> frota) {
        LocalDate hoje = LocalDate.now();
        return upgrades(frota, hoje, hoje.plusDays(1), 0);
    }

    public List<Carro> upgrades(List<Carro> frota, LocalDate retirada,
                                LocalDate devolucao, int kmPrevistos) {
        Objects.requireNonNull(frota, "Frota obrigatória");
        List<Carro> resultado = new ArrayList<>();
        for (Carro carro : frota) {
            if (carro != null && carro.grupo.ordinal() > grupo.ordinal()
                    && carro.isDisponivel(retirada, devolucao, kmPrevistos)) {
                resultado.add(carro);
            }
        }
        resultado.sort(Comparator.comparingInt(carro -> carro.grupo.ordinal()));
        return resultado;
    }

    private int contarCaracteristicasComuns(Carro carro) {
        int comuns = 0;
        if (mesmo(modelo, carro.modelo)) comuns++;
        if (grupo == carro.grupo) comuns++;
        if (mesmo(cor, carro.cor)) comuns++;
        if (mesmo(marca, carro.marca)) comuns++;
        if (ano > 0 && ano == carro.ano) comuns++;
        return comuns;
    }

    private boolean mesmo(String primeiro, String segundo) {
        return primeiro != null && !primeiro.trim().isEmpty() && segundo != null
                && primeiro.equalsIgnoreCase(segundo);
    }

    public void atualizarQuilometragem(int novaQuilometragem) {
        if (novaQuilometragem < quilometragem) throw new IllegalArgumentException("Quilometragem não pode diminuir");
        quilometragem = novaQuilometragem;
    }

    public void atualizarPreparacao(boolean limpo, boolean abastecido) {
        if (estado == Estado.ALUGADO) {
            throw new IllegalStateException("Não é possível preparar um carro já alugado");
        }
        this.limpo = limpo;
        this.abastecido = abastecido;
    }

    public boolean estaPreparadoParaEntrega() { return limpo && abastecido; }

    void registrarDevolucao() {
        limpo = false;
        abastecido = false;
    }

    void registrarRevisao(LocalDate data) {
        dataUltimaRevisao = data;
        kmUltimaRevisao = quilometragem;
    }

    void registrarReserva(Reserva reserva) {
        if (!reservas.contains(reserva)) reservas.add(reserva);
    }

    public void cancelarReservasAbertas() {
        for (Reserva reserva : new ArrayList<>(reservas)) {
            if (reserva.getStatus() == Reserva.Status.ABERTA) {
                reserva.cancelar();
            }
        }
    }

    void liberarReserva(Reserva reserva) { reservas.remove(reserva); }

    void setFilial(Filial filial) { this.filial = filial; }
    public String getChassi() { return chassi; }
    public String getPlaca() { return placa; }
    public String getCor() { return cor; }
    public String getModelo() { return modelo; }
    public int getAno() { return ano; }
    public String getMarca() { return marca; }
    public Grupo getGrupo() { return grupo; }
    public Estado getEstado() { return estado; }
    public int getQuilometragem() { return quilometragem; }
    public Filial getFilial() { return filial; }
    public void setEstado(Estado estado) {
        Objects.requireNonNull(estado, "Estado obrigatório");
        if (estado == Estado.ALUGADO && !estaPreparadoParaEntrega()) {
            throw new IllegalStateException("O carro precisa estar limpo e abastecido");
        }
        this.estado = estado;
    }
}
