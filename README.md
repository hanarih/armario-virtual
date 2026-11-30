### Hana 
**"Seu armário, agora com um assistente pessoal."**

Aplicativo Android, feito em Kotlin, para organizar o guarda-roupa pelo celular. Dá para cadastrar roupas com foto, montar looks e usar a inteligência artificial do Gemini para analisar as peças e sugerir combinações.

### Sobre o projeto

**Marca fictícia: Hana**

**Produto/serviço:** Serviço de organização de guarda-roupa e consultoria de looks.

**Por que é importante:** Escolher o que vestir todos os dias consome tempo e energia. Nosso assistente elimina a indecisão na frente do guarda-roupa e ajuda você a redescobrir e combinar peças que já tem, aproveitando ao máximo o seu armário sem precisar comprar roupas novas.

### Funcionalidades

- **Adicionar roupa:** tira foto ou escolhe da galeria, o Gemini analisa (categoria, cor e estilo) e a peça é salva no armário.
- **Meu Armário:** lista as roupas em grade, com filtros por categoria, cor e estilo.
- **Detalhes da roupa:** mostra a análise e permite editar, compartilhar com outros apps e excluir.
- **Montar Look:** escolhe peças do armário e recebe uma avaliação da combinação.
- **Meus Looks:** guarda os looks salvos, com opção de favoritar, editar o nome, compartilhar e excluir.
- **Looks por Ocasião:** sugere um look para faculdade, trabalho, festa etc., usando as roupas cadastradas.
- **Avaliar meu Look:** avalia o visual completo a partir de uma foto.

### Evolução do projeto

O app foi construído em sete etapas. Cada uma partiu da anterior, sem refazer o que já funcionava.

**Etapa 1 — Base funcional**

- Todas as opções ficavam juntas na tela inicial.
- Criação do banco Room com a tabela de roupas, e integração com o Gemini para analisar a foto e identificar categoria, cor e estilo.
- Armário com filtros, montagem de looks e avaliação de looks.
- O banco passou da versão 1 para a 3: primeiro entrou a tabela de looks, depois a coluna de favorito. As migrações garantem que os dados já salvos não se percam.

**Etapa 2 — Visual e tema claro/escuro**

- Aplicação do Material Design 3 com a paleta do projeto (vermelho, azul claro, preto e creme).
- O app passou a seguir o tema do sistema (claro ou escuro), com as cores definidas em `colors.xml` e `themes.xml` e uma versão de cada em `values-night`.
- A tela inicial virou um painel com cards e ícones, e as demais telas ganharam barra superior com botão de voltar, cards e filtros estilizados.
- Primeiro ícone do aplicativo.

**Etapa 3 — Desempenho e respostas do Gemini**

- *Problema:* a lista do armário travava ao rolar, porque as fotos eram carregadas no tamanho original da câmera, dentro da thread principal.
  *Solução:* as fotos passaram a ser carregadas reduzidas, em segundo plano e com cache.
- *Problema:* as respostas do Gemini apareciam cheias de `*` e `#`.
  *Solução:* um formatador transforma o texto em negrito, títulos e listas.

**Etapa 4 — Requisitos funcionais da disciplina**

- Armário reescrito com **RecyclerView** e layout próprio para cada item.
- Tela de **cadastro** (`CadastroActivity`) para adicionar e editar. No modo adicionar, o fluxo continuou o mesmo: foto, *Analisar roupa* e *Salvar no armário*.
- **Intent implícita** para compartilhar peças e looks com outros apps.
- A foto passou a ser guardada no banco como **URI em String**. As fotos antigas continuam funcionando.
- Textos em **inglês e português do Brasil**, escolhidos pelo idioma do sistema. As categorias, cores e estilos continuam salvos em português no banco, e só a exibição é traduzida, para não quebrar os filtros.
- Uma tela de login com Firebase Authentication chegou a ser feita, mas foi **removida** porque não fazia parte dos requisitos.

**Etapa 5 — Refinamentos de uso**

- Confirmação antes de excluir uma peça ou um look.
- Na edição, a foto não pode mais ser trocada, porque a análise do Gemini pertence a ela.
- Correção do alinhamento dos botões na tela de detalhes do look.

**Etapa 6 — Requisitos não funcionais**

- Código organizado em pacotes: `ui`, `adapter`, `model`, `data` e `util`.
- Antes, cada tela criava o seu próprio banco (7 vezes). Agora existe uma única instância compartilhada.
- As chamadas ao Gemini saíram das telas e foram reunidas em uma classe só (`GeminiService`).
- **ViewBinding** no lugar de `findViewById` em todas as telas.
- **ConstraintLayout** como layout principal das 9 telas.

**Etapa 7 — Busca e identidade do app**

- **Busca por texto** no armário `(ArmarioActivity)`: um campo que filtra a lista junto com os filtros de categoria, cor e estilo. A busca compara o texto digitado com os nomes já traduzidos (função `rotulo` do `Tipo`), então funciona em português e em inglês.
- Novo **nome** e novo **ícone** do aplicativo, gerado pelo Image Asset do Android Studio.
- **Ordenação** do armário por mais recentes, mais antigas e categoria A–Z.

### Antes e depois

| | Início do projeto | Versão final |
|---|---|---|
| Tela inicial | Lista de botões | Painel com cards |
| Lista do armário | Views criadas pelo código | RecyclerView |
| Cadastro | Só adicionar | Adicionar e editar |
| Idioma | Só português | Inglês e português do Brasil |
| Tema | Só claro | Claro e escuro pelo sistema |
| Acesso às views | `findViewById` | ViewBinding |
| Código | Todas as classes em uma pasta | Organizado em pacotes |
| Banco de dados | Um banco por tela | Instância única |
| Busca no armário | Só filtros | Filtros e busca por texto |

### Requisitos do trabalho

| Requisito | Onde foi feito |
|---|---|
| RecyclerView e Intent explícita | `ArmarioActivity` e `RoupaAdapter` abrem `DetalhesRoupaActivity` |
| Intent implícita | Botão **Compartilhar** (`ACTION_SEND`) |
| Cadastro, edição e exclusão | `CadastroActivity`; a exclusão fica no armário e nos detalhes |
| Room e imagem como URI em String | `ArmarioDatabase` e o campo `caminhoImagem` |
| Inglês e português | `values/strings.xml` e `values-pt-rBR/strings.xml` |
| Tema claro e escuro | `colors.xml` e `themes.xml`, com versões em `values-night` |
| ViewBinding e ConstraintLayout | Todas as telas |
| Organização em pacotes | `ui`, `adapter`, `model`, `data` e `util` |

### Tecnologias

Kotlin, Room, RecyclerView, ViewBinding, ConstraintLayout, Material Design 3, Coroutines e Firebase AI Logic (Gemini).

### Observações

- Os dados ficam salvos só no aparelho.
- A análise do Gemini precisa de internet.

### Aviso importante para executar o app

As funções com inteligência artificial (analisar roupa, montar look, looks por ocasião e avaliar look) usam o Gemini pelo Firebase, protegido pelo **Firebase App Check**. O projeto está configurado em modo de depuração, e nesse modo **cada aparelho ou emulador gera um token próprio**, que precisa ser cadastrado no projeto do Firebase.

Por isso, ao rodar o app em um dispositivo novo, a análise pode falhar com a mensagem **"Firebase App Check token is invalid"**. **Isso não é um erro do aplicativo**: é a proteção do Firebase funcionando, e o dispositivo só precisa ser autorizado.

**Como liberar um dispositivo:**

1. Rode o app pelo Android Studio e toque em uma função de IA (por exemplo, *Analisar roupa*), para o erro aparecer.
2. Abra o **Logcat** e filtre por `DebugAppCheckProvider`. Vai aparecer uma linha com o token de depuração (uma sequência longa de letras e números).
3. Envie esse token para **um dos donos do projeto**, que o cadastrará em *Firebase Console → App Check → Gerenciar tokens de depuração*.
4. Depois do cadastro, a análise passa a funcionar nesse dispositivo.

