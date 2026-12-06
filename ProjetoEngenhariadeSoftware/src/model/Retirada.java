package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Retirada {
    private final Filial filialOrigem;

    public Retirada(Filial filialOrigem) {
        this.filialOrigem = Objects.requireNonNull(filialOrigem, "Filial de origem obrigatória");
    }

    public int transferir(Filial destino, List<Carro> carros) {
        Objects.requireNonNull(destino, "Filial de destino obrigatória");
        Objects.requireNonNull(carros, "Lista de carros obrigatória");
        if (destino == filialOrigem) throw new IllegalArgumentException("Origem e destino são iguais");
        List<Carro> transferiveis = new ArrayList<>();
        LocalDate hoje = LocalDate.now();
        for (Carro carro : carros) {
            if (carro.getFilial() == filialOrigem
                    && carro.isDisponivel(hoje, hoje.plusDays(1), 0)
                    && !transferiveis.contains(carro)) {
                transferiveis.add(carro);
            }
        }
        destino.adicionarCarros(transferiveis.toArray(new Carro[0]));
        return transferiveis.size();
    }
}
