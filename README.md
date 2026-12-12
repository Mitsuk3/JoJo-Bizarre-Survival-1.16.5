# JoJo Bizarre Survival — Forge 1.16.5

V18.12 — projeto experimental de migração da V17.52 (Minecraft 1.15.2). Ainda não validado no jogo. 75 Stands, 281 entradas de habilidades (206 além da invocação), 31 protótipos revisados. Todos os relatórios históricos estão no arquivo de origem.

## Enviar o projeto

Carregue os três arquivos binários `jojo-v1812.part01`, `jojo-v1812.part02`, `jojo-v1812.part03` na raiz deste repositório, sem alterar os nomes. Eles são partes do ZIP V18.12 e devem ser enviados juntos. A automação verifica a soma SHA-256 antes de extrair.

## Compilar

A aba Actions contém o workflow **Build Forge 1.16.5 — V18.12**. Ele executa os testes independentes do núcleo, baixa o Forge 36.2.39 com ForgeGradle, compila e reobfusca o código em Java 8. Se passar, disponibiliza o JAR experimental como artefato do run. Falhas de compilação serão registradas nos logs; não há publicação automática como versão jogável.

Preserve os créditos e licenças originais incluídos no projeto. Teste em mundo novo. Não substitua a V17.52 instalada pela versão experimental sem validação.
