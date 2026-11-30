package com.dalia.ProjetoDalia.Service;

import com.dalia.ProjetoDalia.Model.DTOS.Users.SearchDTO;
import com.dalia.ProjetoDalia.Model.DTOS.Users.UserCycleDataDTO;
import com.dalia.ProjetoDalia.Model.DTOS.Users.UsersDTO;
import com.dalia.ProjetoDalia.Model.Repository.SearchRepository;
import com.dalia.ProjetoDalia.Services.EmailService;
import com.dalia.ProjetoDalia.Services.Interface.ISearchService;
import com.dalia.ProjetoDalia.Services.Interface.IUsersService;
import com.dalia.ProjetoDalia.Services.TokenService;
import com.dalia.ProjetoDalia.Services.Users.SearchService;
import com.dalia.ProjetoDalia.builders.BuilderSearch;
import com.dalia.ProjetoDalia.builders.BuilderUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties =
        {"spring.data.mongodb.uri=mongodb+srv://AnaBeatriz:YyxZd5W8EdzNyGHt@dalia10.bmanska.mongodb.net/dalia10?retryWrites=true&w=majority&appName=Dalia10"})
public class TISManterSearchCRUDTest {

    @Autowired
    private ISearchService searchService;

    @Autowired
    private SearchService searchServiceImp;

    @Autowired
    private IUsersService usersService;

    @Autowired
    private SearchRepository searchRepository;

    @MockitoBean
    private EmailService emailService;

    @MockitoBean
    private TokenService tokenService;

    // Variáveis para rastrear APENAS os registros criados neste teste
    private String usuarioTesteId;
    private String searchTesteId;

    @AfterEach
    void limparApenasEntidadesDoTeste() {
        // Apaga somente a Search criada no teste (se existir)
        if (searchTesteId != null && searchRepository.existsById(searchTesteId)) {
            searchRepository.deleteById(searchTesteId);
        }
        if (usuarioTesteId != null && searchRepository.existsById(usuarioTesteId)) {
            searchRepository.deleteById(usuarioTesteId);
        }

        // Apaga somente o Usuário criado no teste (nunca usa deleteAll)
        if (usuarioTesteId != null) {
            usersService.deleteUser(usuarioTesteId);
        }

        usuarioTesteId = null;
        searchTesteId = usuarioTesteId;
    }

    @Test
    void ct01_quando_informacoes_validas_save_com_sucesso() {
        // DADO que existe um usuário válido e uma pesquisa preenchida
        UsersDTO usuarioParaCadastrar = BuilderUser.umUsuario()
                .comEmail("teste.search.ct01@dalia.com")
                .buildDTO();
        UsersDTO usuarioRetornado = usersService.createUser(usuarioParaCadastrar);
        usuarioTesteId = usuarioRetornado.id();

        SearchDTO searchParaSalvar = BuilderSearch.umaPesquisa().buildDTO();

        // QUANDO a pesquisa é salva para o usuário
        SearchDTO searchRetornada = searchService.saveOrUpdateSearchForUser(usuarioTesteId, searchParaSalvar)
                .orElseThrow(() -> new RuntimeException("Não foi possível salvar a pesquisa"));

        // Guarda o ID se o SearchDTO possuir campo id, ou usa o do usuário
        if (usuarioRetornado.id() != null) {
            searchTesteId = usuarioRetornado.id();
        }

        // ENTÃO os dados retornados e persistidos devem corresponder ao esperado
        assertNotNull(usuarioTesteId, "O ID do usuário gerado pelo MongoDB não deve ser nulo");
        assertEquals(20, searchRetornada.age());
        assertFalse(searchRetornada.regularMenstruation());
        assertFalse(searchRetornada.useContraceptive());
        assertEquals(LocalDate.of(2026, 11, 2), searchRetornada.lastMenstruationDay());
        assertEquals(28, searchRetornada.cycleDuration());
    }

    @Test
    void ct02_quando_consultar_search_por_usuario_retorna_dados() {
        // DADO que um usuário possui uma pesquisa salva
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.search.ct02@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        SearchDTO salva = searchService.saveOrUpdateSearchForUser(
                usuarioTesteId,
                BuilderSearch.umaPesquisa().buildDTO()
        ).orElseThrow();

        // QUANDO buscar a pesquisa pelo ID do usuário
        Optional<SearchDTO> searchConsultada = searchService.getSearchByIdUsers(usuarioTesteId);

        // ENTÃO a pesquisa deve ser encontrada com os valores corretos
        assertTrue(searchConsultada.isPresent(), "A pesquisa deve existir para o usuário");
        assertEquals(20, searchConsultada.get().age());
        assertEquals(28, searchConsultada.get().cycleDuration());
    }

    @Test
    void ct03_quando_atualizar_search_existente_dados_sao_modificados() {
        // DADO que um usuário já possui uma pesquisa cadastrada
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.search.ct03@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        SearchDTO inicial = searchService.saveOrUpdateSearchForUser(
                usuarioTesteId,
                BuilderSearch.umaPesquisa().buildDTO()
        ).orElseThrow();

        // QUANDO atualizar os dados da pesquisa para o mesmo usuário
        SearchDTO dadosAtualizados = new SearchDTO(
                25,
                true,
                true,
                "Pílula Anticoncepcional",
                LocalDate.of(2026, 11, 10),
                30,
                null,
                null,
                0,
                0
        );

        SearchDTO searchAtualizada = searchService.saveOrUpdateSearchForUser(usuarioTesteId, dadosAtualizados)
                .orElseThrow(() -> new RuntimeException("Falha ao atualizar pesquisa"));

        // ENTÃO os novos valores devem substituir os antigos
        assertEquals(25, searchAtualizada.age());
        assertTrue(searchAtualizada.regularMenstruation());
        assertTrue(searchAtualizada.useContraceptive());
        assertEquals("Pílula Anticoncepcional", searchAtualizada.contraceptiveType());
        assertEquals(30, searchAtualizada.cycleDuration());
    }

    @Test
    void ct04_quando_deletar_search_nao_deve_mais_existir() {
        // DADO que um usuário possui uma pesquisa salva
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.search.ct04@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        SearchDTO salva = searchService.saveOrUpdateSearchForUser(
                usuarioTesteId,
                BuilderSearch.umaPesquisa().buildDTO()
        ).orElseThrow();
        String idParaDeletar = usuarioTesteId;

        // QUANDO deletar a pesquisa específica
        searchService.deleteSearch(idParaDeletar);

        // ENTÃO ela não deve mais ser encontrada
        assertFalse(searchRepository.findById(idParaDeletar).isPresent());
    }

    @Test
    void ct05_quando_consultar_status_calendario_retorna_dados_calculados() {
        // DADO um usuário com a pesquisa padrão do BuilderSearch salva
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.calendario.ct05@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        SearchDTO pesquisaSalva = searchService.saveOrUpdateSearchForUser(
                usuarioTesteId,
                BuilderSearch.umaPesquisa().buildDTO()
        ).orElseThrow();

        // QUANDO consultar o status do calendário
        UserCycleDataDTO status = searchServiceImp.getStatusCalendario(usuarioTesteId);

        // ENTÃO deve retornar os cálculos baseados na pesquisa que salvamos
        assertNotNull(status);
        assertEquals(pesquisaSalva.lastMenstruationDay(), status.lastMenstruationDay());
        assertEquals(pesquisaSalva.lastMenstruationDay().plusDays(4), status.fimMenstruacao());
        assertNotNull(status.inicioPeriodoFertil());
        assertNotNull(status.fimPeriodoFertil());
        assertNotNull(status.diaOvulacao());
    }

    @Test
    void ct06_quando_registrar_clique_botao_atualiza_menstruacao_para_hoje() {
        // DADO um usuário com a pesquisa padrão do BuilderSearch salva
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.botao.ct06@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        searchService.saveOrUpdateSearchForUser(
                usuarioTesteId,
                BuilderSearch.umaPesquisa().buildDTO()
        ).orElseThrow();

        // QUANDO registrar o clique no botão de menstruação
        UserCycleDataDTO statusAtualizado = searchServiceImp.registrarCliqueBotao(usuarioTesteId);

        // ENTÃO a última menstruação passa a ser hoje, zera o atraso e ativa isMenstruando
        assertNotNull(statusAtualizado);
        assertEquals(LocalDate.now(), statusAtualizado.lastMenstruationDay());
        assertTrue(statusAtualizado.isMenstruando());
        assertEquals(0L, statusAtualizado.diasDeAtraso());
    }

    @Test
    void ct07_quando_registrar_clique_sem_pesquisa_lanca_excecao() {
        // DADO um usuário sem pesquisa inicial
        UsersDTO usuario = usersService.createUser(
                BuilderUser.umUsuario().comEmail("teste.sempesquisa.ct07@dalia.com").buildDTO()
        );
        usuarioTesteId = usuario.id();

        // QUANDO tentar registrar o clique do botão
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            searchServiceImp.registrarCliqueBotao(usuarioTesteId);
        });

        // ENTÃO lança a mensagem esperada
        assertEquals("Usuário ainda não fez a pesquisa inicial", exception.getMessage());
    }
}