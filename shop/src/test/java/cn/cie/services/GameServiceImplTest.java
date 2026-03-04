package cn.cie.services;

import cn.cie.entity.Game;
import cn.cie.entity.Tag;
import cn.cie.entity.dto.GameDTO;
import cn.cie.mapper.*;
import cn.cie.services.impl.GameServiceImpl;
import cn.cie.utils.MsgCenter;
import cn.cie.utils.RedisUtil;
import cn.cie.utils.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * GameServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
class GameServiceImplTest {

    @Mock private GameMapper gameMapper;
    @Mock private KindMapper kindMapper;
    @Mock private KindmapperMapper kindmapperMapper;
    @Mock private TagmapperMapper tagmapperMapper;
    @Mock private TagMapper tagMapper;
    @Mock private ImgMapper imgMapper;
    @Mock private RedisUtil<GameDTO> redisUtil;

    @InjectMocks
    private GameServiceImpl gameService;

    // ─── 工厂方法 ────────────────────────────────────────

    private Game buildGame(int id, Byte stat) {
        Game g = new Game();
        g.setId(id);
        g.setName("Game-" + id);
        g.setStat(stat);
        g.setPrice(99.0);
        return g;
    }

    // ═══════════════════ getById() ═══════════════════

    @Test
    void getById_notFound_fails() {
        when(gameMapper.selectById(999)).thenReturn(null);

        Result result = gameService.getById(999);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void getById_found_returnsGameDTO() {
        Game game = buildGame(1, Game.STAT_OK);
        when(gameMapper.selectById(1)).thenReturn(game);
        when(tagmapperMapper.selectByGame(1)).thenReturn(Collections.emptyList());
        when(imgMapper.selectByGame(1)).thenReturn(Arrays.asList("/img/game1.jpg"));

        Result result = gameService.getById(1);

        assertTrue(result.isSuccess());
        GameDTO dto = (GameDTO) result.getData();
        assertNotNull(dto);
    }

    @Test
    void getById_withTags_populatesTags() {
        Game game = buildGame(1, Game.STAT_OK);
        Tag tag = new Tag(); tag.setId(10); tag.setName("动作");

        when(gameMapper.selectById(1)).thenReturn(game);
        when(tagmapperMapper.selectByGame(1)).thenReturn(Arrays.asList(10));
        when(tagMapper.selectByIds(Arrays.asList(10))).thenReturn(Arrays.asList(tag));
        when(imgMapper.selectByGame(1)).thenReturn(Collections.emptyList());

        Result result = gameService.getById(1);

        assertTrue(result.isSuccess());
        // tagMapper 应被调用去获取标签详情
        verify(tagMapper, times(1)).selectByIds(any());
    }

    // ═══════════════════ search() ═══════════════════

    @Test
    void search_noResults_returnsEmptyList() {
        when(kindMapper.selectIdByLikeName("xxxx")).thenReturn(Collections.emptyList());
        when(tagMapper.selectIdByLikeName("xxxx")).thenReturn(Collections.emptyList());
        when(gameMapper.selectByInfo("xxxx")).thenReturn(Collections.emptyList());

        Result result = gameService.search("xxxx");

        assertTrue(result.isSuccess());
        List<?> data = (List<?>) result.getData();
        assertEquals(0, data.size());
    }

    @Test
    void search_matchByName_returnsGames() {
        Game game = buildGame(1, Game.STAT_OK);
        when(kindMapper.selectIdByLikeName("action")).thenReturn(Collections.emptyList());
        when(tagMapper.selectIdByLikeName("action")).thenReturn(Collections.emptyList());
        when(gameMapper.selectByInfo("action")).thenReturn(Arrays.asList(game));
        when(imgMapper.selectByGame(1)).thenReturn(Collections.emptyList());

        Result result = gameService.search("action");

        assertTrue(result.isSuccess());
        List<?> data = (List<?>) result.getData();
        assertEquals(1, data.size());
    }

    @Test
    void search_matchByKind_returnsGames() {
        Game game = buildGame(1, Game.STAT_OK);
        when(kindMapper.selectIdByLikeName("角色扮演")).thenReturn(Arrays.asList(3));
        when(tagMapper.selectIdByLikeName("角色扮演")).thenReturn(Collections.emptyList());
        when(kindmapperMapper.selectBatchByKinds(Arrays.asList(3))).thenReturn(Arrays.asList(1));
        when(gameMapper.selectByIdsAndInfo(any(), eq("角色扮演"))).thenReturn(Arrays.asList(game));
        when(imgMapper.selectByGame(1)).thenReturn(Collections.emptyList());

        Result result = gameService.search("角色扮演");

        assertTrue(result.isSuccess());
        List<?> data = (List<?>) result.getData();
        assertEquals(1, data.size());
        // 有 kind 命中时，不应调用 selectByInfo（只用 selectByIdsAndInfo）
        verify(gameMapper, never()).selectByInfo(any());
    }

    // ═══════════════════ getRandomGames() ═══════════════════

    @Test
    void getRandomGames_cacheHit_doesNotQueryDb() {
        GameDTO cached = new GameDTO(buildGame(1, Game.STAT_OK), null, Collections.emptyList());
        when(redisUtil.lall(RedisUtil.EVERYDAY, GameDTO.class)).thenReturn(Arrays.asList(cached));

        Result result = gameService.getRandomGames();

        assertTrue(result.isSuccess());
        // 缓存命中，不应查询数据库
        verify(gameMapper, never()).selectByStat(any());
    }

    @Test
    void getRandomGames_cacheMiss_queriesDb() {
        when(redisUtil.lall(RedisUtil.EVERYDAY, GameDTO.class)).thenReturn(Collections.emptyList());
        when(gameMapper.selectByStat(Game.STAT_OK)).thenReturn(Collections.emptyList());

        Result result = gameService.getRandomGames();

        assertTrue(result.isSuccess());
        verify(gameMapper, times(1)).selectByStat(Game.STAT_OK);
    }

    @Test
    void getRandomGames_fewGames_returnsAll() {
        // 少于 5 个游戏时，全部返回
        List<Game> games = Arrays.asList(
                buildGame(1, Game.STAT_OK),
                buildGame(2, Game.STAT_OK)
        );
        when(redisUtil.lall(RedisUtil.EVERYDAY, GameDTO.class)).thenReturn(Collections.emptyList());
        when(gameMapper.selectByStat(Game.STAT_OK)).thenReturn(games);
        when(imgMapper.selectByGame(anyInt())).thenReturn(Collections.emptyList());

        Result result = gameService.getRandomGames();

        assertTrue(result.isSuccess());
        List<?> data = (List<?>) result.getData();
        assertEquals(2, data.size());
    }

    // ═══════════════════ newestGames() ═══════════════════

    @Test
    void newestGames_cacheHit_doesNotQueryDb() {
        when(redisUtil.lall(RedisUtil.NEWESTGAME, GameDTO.class))
                .thenReturn(Arrays.asList(new GameDTO(buildGame(1, Game.STAT_OK), null, Collections.emptyList())));

        gameService.newestGames();

        verify(gameMapper, never()).selectByStatOrderByDate(any());
    }

    @Test
    void newestGames_cacheMiss_writesToCache() {
        when(redisUtil.lall(RedisUtil.NEWESTGAME, GameDTO.class)).thenReturn(Collections.emptyList());
        when(gameMapper.selectByStatOrderByDate(Game.STAT_OK))
                .thenReturn(Arrays.asList(buildGame(1, Game.STAT_OK)));
        when(imgMapper.selectByGame(1)).thenReturn(Collections.emptyList());

        gameService.newestGames();

        // 查询后应写入缓存
        verify(redisUtil, times(1)).rpushObjectEx(eq(RedisUtil.NEWESTGAME), any(), anyInt(), any());
    }

    // ═══════════════════ getFreeGames() ═══════════════════

    @Test
    void getFreeGames_returnsZeroPricedGames() {
        Game free = buildGame(1, Game.STAT_OK);
        free.setPrice(0.0);
        when(gameMapper.selectFreeGames()).thenReturn(Arrays.asList(free));
        when(imgMapper.selectByGame(1)).thenReturn(Collections.emptyList());

        Result result = gameService.getFreeGames();

        assertTrue(result.isSuccess());
        List<?> data = (List<?>) result.getData();
        assertEquals(1, data.size());
    }

    // ═══════════════════ exists() ═══════════════════

    @Test
    void exists_gameFound_returnsTrue() {
        when(gameMapper.selectById(1)).thenReturn(new Game());
        assertTrue(gameService.exists(1));
    }

    @Test
    void exists_gameNotFound_returnsFalse() {
        when(gameMapper.selectById(999)).thenReturn(null);
        assertFalse(gameService.exists(999));
    }
}
