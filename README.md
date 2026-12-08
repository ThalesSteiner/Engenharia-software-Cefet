# Engenharia-software-Cefet

Sistema de locação de carros **Você-Aluga** em Java, no padrão **MVC**, com banco **SQLite**.

## Estrutura (`ProjetoEngenhariadeSoftware/`)

| Pasta | Camada | O que tem |
|---|---|---|
| `src/view` | View | `Reserva.java`: telas em Swing (login, menus do cliente e do funcionário, cadastros, listagens em tabela com busca, fluxo de reserva, devolução). **Classe principal (`main`).** |
| `src/controller` | Controller | `UsuarioController` (login, cadastro, perfil, clientes e funcionários), `FrotaController` (carros e filiais), `ReservaController` (fluxo de reserva, contratos, NFS, devolução), `Entrada` (converte o texto das telas para datas/números/enums). |
| `src/model` | Model | Regras de negócio (Cliente, Carro, Reserva, Contrato, Pagamento, Devolução...). |
| `src/dao` | Banco | `Conexao` (PostgreSQL/Neon pelo `.env`, ou SQLite local) e um DAO por tabela. As tabelas e os dados iniciais são criados sozinhos na primeira execução. |
| `test` | Testes | Testes unitários JUnit 5 do Controller e do banco (cada teste usa um banco temporário). |
| `lib` | Bibliotecas | `postgresql` e `sqlite-jdbc` (drivers do banco) e `junit-platform-console-standalone` (testes). |

A pasta `src/locadora` é a versão antiga das classes e não é usada.

Fluxo: **View** coleta os dados → **Controller** valida, converte e chama o **Model** → o Controller grava o resultado no banco pelos **DAOs**.

## Como rodar

Precisa do **JDK 17 ou mais novo** (`java` e `javac` no PATH).

- **Windows:** dois cliques em `ProjetoEngenhariadeSoftware/executar.bat` (ou rode pelo terminal).
- **Linux/macOS:** `./ProjetoEngenhariadeSoftware/executar.sh`

### Qual banco é usado

- **PostgreSQL na nuvem (Neon), compartilhado pelo grupo:** crie o arquivo `ProjetoEngenhariadeSoftware/.env` a partir do `.env.example`, com a linha `DB_URL=...` (a connection string está com o Thales). As tabelas e os dados iniciais são criados sozinhos.
- **SQLite local (plano B):** sem o `.env`, o sistema cria `locadora.db` na pasta `ProjetoEngenhariadeSoftware`. Para começar do zero, é só apagar esse arquivo.

⚠️ O `.env` tem a senha do banco e está no `.gitignore`. **Nunca faça commit dele**; passe o arquivo por mensagem privada.

### Logins

- **Funcionário:** usuário `adm`, senha `adm`. Outros funcionários são cadastrados na área do funcionário, em *Modificar funcionário*, e entram pelo CPF ou pelo ID.
- **Cliente:** clique em *Cadastrar* na tela de login. O motorista precisa ter mais de 25 anos e CNH válida até a devolução.

### Dados iniciais

- 2 filiais: `11.111.111/0001-11` (principal) e `22.222.222/0001-22`
- 6 carros (2 de cada grupo) na filial principal
- Diárias: grupo A R$ 120, B R$ 180, C R$ 260 (tabela `tarifa`)

### Validações importantes

- CPF do cliente e do motorista, CNH e CPF do gerente: somente 11 dígitos; CNPJ: 14 dígitos.
- O motorista deve ter mais de 25 anos. A emissão da CNH não pode ser futura, e a validade não pode estar vencida; para reservar, ela deve continuar válida até a devolução.
- Chassi do carro: 17 caracteres alfanuméricos; placa: 7. O estado do carro é obrigatório ao adicionar ou editar.
- Funcionário: CPF com 11 dígitos; nome, ID, senha, e-mail e cargo obrigatórios; salário não negativo; filial, se informada, precisa existir. CPF e ID não podem se repetir entre clientes e funcionários, e o funcionário logado não pode remover o próprio cadastro.
- Não é possível colocar em manutenção um carro alugado. Reservas ainda abertas do carro são canceladas, assim como seus contratos.

## Testes unitários

- **Windows:** `ProjetoEngenhariadeSoftware/testar.bat`
- **Linux/macOS:** `./ProjetoEngenhariadeSoftware/testar.sh`

Os testes usam sempre um banco SQLite temporário: nunca mexem no banco do Neon. São 54 testes: login e cadastro de clientes e funcionários, validações de documentos e datas, carros e filiais, fluxo completo de reserva (contrato → pagamento → NFS → estoque), upgrade com a tarifa do grupo pedido, carro indisponível e similares, cancelamento, devolução com imposto de 2% e taxa de outra filial, e persistência ao reabrir o banco.

## Tabelas do banco

`filial`, `carro`, `motorista`, `cliente`, `funcionario`, `tarifa`, `reserva`, `contrato`, `nfs`. O SQL está em `src/dao/BancoDeDados.java`.

## Limitações conhecidas

- A devolução só pode ser registrada na mesma execução em que a reserva foi paga, porque o Model guarda o estado do pagamento em memória. Reservas pagas em uma execução anterior continuam como `EXECUTANDO`; o funcionário pode liberar o carro em *Modificar carros → Editar* (estado `DISPONIVEL`).
- Reservas que ficaram abertas há mais de 30 minutos (programa fechado no meio do fluxo) são canceladas automaticamente na próxima execução.
- Cada execução carrega carros e filiais ao abrir. Se duas pessoas usarem o banco compartilhado ao mesmo tempo, uma só vê as mudanças de frota da outra depois de reabrir o programa.
- O seguro é considerado compatível (locação nacional) e o banco recebedor impresso na NFS é fixo.
- A quilometragem prevista precisa deixar o carro abaixo de 10.000 km desde a última revisão; exatamente 10.000 km já o torna indisponível. Assim, pedir 10.000 km pode deixar toda a frota indisponível quando os carros estão no limite da revisão.
