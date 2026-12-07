
# Wassup

O Wassup é um aplicativo de rede social inspirado no Orkut,
desenvolvido em Kotlin com Jetpack Compose para a disciplina
de Programação para Dispositivos Móveis da ULBRA.

## Objetivo

Permitir que usuários criem perfis, façam amizades,
participem de comunidades e interajam por meio de
tópicos e comentários.

## Funcionalidades

- Cadastro e login de usuários
- Edição de nome, biografia e foto de perfil
- Utilização da câmera e da galeria de fotos
- Busca de usuários e envio de solicitações de amizade
- Aceitação de convites e lista de amigos
- Criação e participação em comunidades
- Criação, edição e exclusão de tópicos
- Publicação, edição e exclusão de comentários
- Persistência de tópicos e comentários com Room
- Ordenação de tópicos por data ou popularidade
- Armazenamento da preferência de ordenação com DataStore
- Consulta de cidade e estado pelo CEP usando ViaCEP
- Tratamento de carregamento e erros de conexão

## Telas

- Login e cadastro
- Meu Perfil
- Perfil de outros usuários
- Amigos
- Comunidades
- Detalhes da comunidade
- Criação de tópicos
- Detalhes dos tópicos e comentários
- Ajustes

## Tecnologias utilizadas

- Kotlin
- Jetpack Compose
- Material Design 3
- Navigation Compose
- Room
- DataStore
- Retrofit
- Gson
- API ViaCEP
- SharedPreferences

## Como executar

1. Instale o Android Studio.
2. Clone ou baixe este repositório.
3. Abra a pasta do projeto no Android Studio.
4. Aguarde a sincronização do Gradle.
5. Selecione um emulador Android ou conecte um celular.
6. Clique em Run para executar o aplicativo.

A consulta ao ViaCEP necessita de conexão com a internet.

## Testes realizados

- Validação de campos vazios
- Rotação da tela
- Persistência após fechar e abrir o aplicativo
- Consulta ao ViaCEP com e sem internet
- Recuperação da conexão com o botão Tentar de novo
- Funcionamento do Room e do DataStore
- Instalação e execução do APK de release

## Projeto acadêmico

Desenvolvido para a disciplina de Programação para
Dispositivos Móveis.

ULBRA — 2026/2

Professor: Jean Pinzon
